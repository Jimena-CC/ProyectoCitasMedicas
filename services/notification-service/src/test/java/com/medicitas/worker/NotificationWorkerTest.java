package com.medicitas.worker;

import io.opentelemetry.api.GlobalOpenTelemetry;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanContext;
import io.opentelemetry.api.trace.TraceFlags;
import io.opentelemetry.api.trace.TraceState;
import org.junit.jupiter.api.Test;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

class NotificationWorkerTest {

    @Test
    void dispatchEventValidatesFields() {
        assertThat(new DispatchEvent(1L, 1, 10L, 0).valid()).isTrue();
        assertThat(new DispatchEvent(1L, 1, 10L, 100).valid()).isTrue();

        assertThat(new DispatchEvent(0L, 1, 10L, 0).valid()).isFalse();
        assertThat(new DispatchEvent(1L, 2, 10L, 0).valid()).isFalse();
        assertThat(new DispatchEvent(1L, 1, 0L, 0).valid()).isFalse();
        assertThat(new DispatchEvent(1L, 1, 10L, -1).valid()).isFalse();
        assertThat(new DispatchEvent(1L, 1, 10L, 101).valid()).isFalse();
    }

    @Test
    void traceContextHandlesNullAndValidTraceparent() {
        var rootContext = TraceContext.extract(null);
        assertThat(Span.fromContext(rootContext).getSpanContext().isValid()).isFalse();

        String traceparent = "00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01";
        var extracted = TraceContext.extract(traceparent);
        SpanContext spanContext = Span.fromContext(extracted).getSpanContext();
        assertThat(spanContext.isValid()).isTrue();
        assertThat(spanContext.getTraceId()).isEqualTo("4bf92f3577b34da6a3ce929d0e0e4736");
        assertThat(spanContext.getSpanId()).isEqualTo("00f067aa0ba902b7");

        // Ensure headers() returns a mutable map without throwing
        GlobalOpenTelemetry.resetForTest();
        Span span = Span.wrap(SpanContext.createFromRemoteParent(
                "4bf92f3577b34da6a3ce929d0e0e4736",
                "00f067aa0ba902b7",
                TraceFlags.getSampled(),
                TraceState.getDefault()
        ));
        try (var ignored = span.makeCurrent()) {
            var headers = TraceContext.headers();
            assertThat(headers).containsKey("traceparent");
        }
    }

    @Test
    void dispatchHandlerRejectsInvalidConfiguration() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        String validToken = "a".repeat(32);

        assertThatThrownBy(() -> new DispatchHandler(jdbc, false, 0, 10, "http://localhost:8080/internal", validToken))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new DispatchHandler(jdbc, false, 3, 0, "http://localhost:8080/internal", validToken))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new DispatchHandler(jdbc, false, 3, 10, "http://localhost:8080/internal", "short"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void dlqReplayRejectsInvalidKindOrLimit() {
        BrokerConnection broker = mock(BrokerConnection.class);
        ConfigurableApplicationContext ctx = mock(ConfigurableApplicationContext.class);

        assertThatThrownBy(() -> new DlqReplay(broker, ctx, "unknown", 20, false))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new DlqReplay(broker, ctx, "notification", 0, false))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new DlqReplay(broker, ctx, "reporting", 101, false))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
