package com.medicitas.api.messaging;
import org.springframework.context.annotation.Profile;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import io.swagger.v3.oas.annotations.Hidden;

@RestController
@Hidden
@Profile("broker-publisher")
@RequestMapping("/internal/v1/notifications")
public class InternalNotificationController {
    private final NotificationStateService state;
    private final byte[] secret;
    public InternalNotificationController(NotificationStateService state, @Value("${internal.notification.token}") String token) {
        if(token.length()<32) throw new IllegalArgumentException("INTERNAL_NOTIFICATION_TOKEN debe tener al menos 32 caracteres");
        this.state=state; this.secret=token.getBytes(StandardCharsets.UTF_8);
    }
    @PostMapping("/outcome")
    public ResponseEntity<String> outcome(@RequestHeader(value="X-Internal-Token",defaultValue="") String token, @RequestBody Outcome request) {
        if(!MessageDigest.isEqual(secret,token.getBytes(StandardCharsets.UTF_8))) return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        if(request.eventId()<1 || request.notificationId()<1 || request.attempt()<0 || request.attempt()>100 || request.maxAttempts()<1 || request.maxAttempts()>100 || request.retryMinutes()<1 || request.retryMinutes()>1440) return ResponseEntity.badRequest().build();
        return ResponseEntity.ok(state.apply(request));
    }
    public record Outcome(long eventId,long notificationId,int attempt,boolean simulatedFailure,int maxAttempts,int retryMinutes) {}
}
