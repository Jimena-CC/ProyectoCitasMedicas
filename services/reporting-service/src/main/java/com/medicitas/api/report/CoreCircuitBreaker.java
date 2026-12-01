package com.medicitas.api.report;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import org.springframework.web.client.RestClientResponseException;
import java.time.Duration;
final class CoreCircuitBreaker {
    private CoreCircuitBreaker() {}
    static CircuitBreaker create() {
        return CircuitBreaker.of("reporting-core", CircuitBreakerConfig.custom()
            .slidingWindowSize(10).minimumNumberOfCalls(5).failureRateThreshold(50)
            .waitDurationInOpenState(Duration.ofSeconds(30)).permittedNumberOfCallsInHalfOpenState(2)
            .ignoreException(e -> e instanceof RestClientResponseException r && r.getStatusCode().is4xxClientError())
            .build());
    }
}
