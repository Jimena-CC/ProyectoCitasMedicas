package com.medicitas.worker;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Value;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
@Service
@Profile("broker-consumer")
public class DispatchHandler {
    private final JdbcTemplate jdbc;
    private final boolean fail;
    private final int maxAttempts,retryMinutes;
    private final URI endpoint;
    private final String token;
    private final HttpClient client=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
    public DispatchHandler(JdbcTemplate jdbc,@Value("${messaging.simulate-failure:false}") boolean fail,@Value("${messaging.max-attempts:3}") int maxAttempts,@Value("${messaging.retry-minutes:10}") int retryMinutes,@Value("${internal.notification.url}") String url,@Value("${internal.notification.token}") String token) {
        if(maxAttempts<1 || maxAttempts>100 || retryMinutes<1 || retryMinutes>1440 || token.length()<32) throw new IllegalArgumentException("Configuracion de notificaciones invalida");
        this.jdbc=jdbc;this.fail=fail;this.maxAttempts=maxAttempts;this.retryMinutes=retryMinutes;this.endpoint=URI.create(url);this.token=token;
    }
    @Transactional(rollbackFor=Exception.class) public String dispatch(long eventId,long id,int attempt) throws Exception {
        // Claim by unique event ID; rollback on transient HTTP failure, ACK only after commit.
        int claimed=jdbc.update("INSERT INTO dispatch_receipt(event_id,notification_id,attempt,result) VALUES (?,?,?,'processing') ON CONFLICT DO NOTHING",eventId,id,attempt);
        if(claimed==0) return "duplicate";
        String body="{\"eventId\":"+eventId+",\"notificationId\":"+id+",\"attempt\":"+attempt+",\"simulatedFailure\":"+fail+",\"maxAttempts\":"+maxAttempts+",\"retryMinutes\":"+retryMinutes+"}";
        var request=HttpRequest.newBuilder(endpoint).timeout(Duration.ofSeconds(10)).header("Content-Type","application/json").header("X-Internal-Token",token);
        TraceContext.headers().forEach((key,value)->request.header(key,value.toString()));
        var response=client.send(request.POST(HttpRequest.BodyPublishers.ofString(body)).build(),HttpResponse.BodyHandlers.ofString());
        if(response.statusCode()!=200 || !java.util.Set.of("sent","failed","retry","cancelled","ignored").contains(response.body())) throw new IllegalStateException("Respuesta interna no valida: "+response.statusCode());
        jdbc.update("UPDATE dispatch_receipt SET result=?,completed_at=now() WHERE event_id=?",response.body(),eventId);
        return response.body();
    }
}
