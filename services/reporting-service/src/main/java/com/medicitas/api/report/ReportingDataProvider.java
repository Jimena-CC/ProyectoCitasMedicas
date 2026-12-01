package com.medicitas.api.report;
import com.medicitas.api.common.BusinessException;
import com.medicitas.api.common.ErrorCodes;
import com.medicitas.api.common.ErrorResponse;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Gauge;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import java.net.http.HttpClient;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
@Service
public class ReportingDataProvider {
    private final RestClient core;
    private final CircuitBreaker breaker;
    private final SnapshotStore store;
    private final MeterRegistry metrics;
    public ReportingDataProvider(@Value("${reporting.core-url:http://api-service:8080}") String url,SnapshotStore store,MeterRegistry metrics){
        var factory=new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build());
        factory.setReadTimeout(Duration.ofSeconds(10));
        breaker=CoreCircuitBreaker.create();
        Gauge.builder("medicitas.reporting.core.circuit.state", breaker, b -> switch(b.getState()) {case OPEN, FORCED_OPEN -> 1; case HALF_OPEN -> 2; default -> 0;}).register(metrics);
        breaker.getEventPublisher().onCallNotPermitted(event -> metrics.counter("medicitas.reporting.core.rejected").increment());
        this.core=RestClient.builder().baseUrl(url).requestFactory(factory).build();this.store=store;this.metrics=metrics;
    }
    public ReportingSnapshot fetch(LocalDate from, LocalDate to,String authorization){
        if(authorization==null || !authorization.startsWith("Bearer ") || authorization.length()<=7)
            throw BusinessException.unauthorized(ErrorCodes.UNAUTHORIZED,"Debes iniciar sesión para continuar.");
        ReportService.validateRange(from,to);
        ReportingSnapshot snapshot;
        try {
            snapshot=breaker.executeSupplier(() -> core.get().uri(builder->builder.path("/internal/v1/reporting/snapshot").queryParam("from",from).queryParam("to",to).build())
                .header("Authorization",authorization).retrieve().body(ReportingSnapshot.class));
        } catch(RestClientResponseException e){
            if(e.getStatusCode().value()==401 || e.getStatusCode().value()==403){
                ErrorResponse error=null;
                try{error=e.getResponseBodyAs(ErrorResponse.class);}catch(RuntimeException ignored){}
                if(error!=null)throw new BusinessException(e.getStatusCode(),error.code(),error.message(),error.fields()==null?List.of():error.fields());
                throw new BusinessException(e.getStatusCode(),e.getStatusCode().value()==401?ErrorCodes.UNAUTHORIZED:ErrorCodes.FORBIDDEN,"No tienes autorización para realizar esta operación.",List.of());
            }
            metrics.counter("medicitas.reporting.snapshot.errors").increment();throw unavailable();
        } catch(CallNotPermittedException | RestClientException e){metrics.counter("medicitas.reporting.snapshot.errors").increment();throw unavailable();}
        if(snapshot==null || !from.equals(snapshot.from()) || !to.equals(snapshot.to()) || snapshot.appointments()==null || snapshot.slots()==null || snapshot.specialtyIds()==null || snapshot.locationIds()==null){
            metrics.counter("medicitas.reporting.snapshot.errors").increment();throw unavailable();
        }
        var persisted=store.storeAndRead(snapshot);
        metrics.counter("medicitas.reporting.snapshot.success").increment();return persisted;
    }
    private BusinessException unavailable(){return new BusinessException(HttpStatus.SERVICE_UNAVAILABLE,"CORE_UNAVAILABLE","No se pudo actualizar el reporte. Inténtalo nuevamente.",List.of());}
}
