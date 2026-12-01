package com.medicitas.api.report;
import org.junit.jupiter.api.Test;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.http.HttpStatus;
import static org.junit.jupiter.api.Assertions.*;
class CoreCircuitBreakerTest {
    @Test void opensAfterFailures() {
        var breaker=CoreCircuitBreaker.create();
        for(int i=0;i<5;i++) assertThrows(RestClientException.class, () -> breaker.executeSupplier(() -> {throw new RestClientException("offline");}));
        assertEquals(CircuitBreaker.State.OPEN, breaker.getState());
        assertThrows(CallNotPermittedException.class, () -> breaker.executeSupplier(() -> "ok"));
    }
    @Test void authenticationErrorsDoNotOpenCircuit() {
        var breaker=CoreCircuitBreaker.create();
        for(int i=0;i<10;i++) assertThrows(HttpClientErrorException.class, () -> breaker.executeSupplier(() -> {throw new HttpClientErrorException(HttpStatus.UNAUTHORIZED);}));
        assertEquals(CircuitBreaker.State.CLOSED, breaker.getState());
    }
}
