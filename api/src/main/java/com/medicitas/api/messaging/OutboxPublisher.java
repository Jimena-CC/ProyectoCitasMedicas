package com.medicitas.api.messaging;

import com.rabbitmq.client.*;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;

@Component
@Profile("broker-publisher")
public class OutboxPublisher {
    private final JdbcTemplate jdbc;
    private final TransactionTemplate tx;
    private final BrokerConnection broker;
    private final MeterRegistry metrics;
    public OutboxPublisher(JdbcTemplate jdbc, TransactionTemplate tx, BrokerConnection broker, MeterRegistry metrics) {
        this.jdbc = jdbc; this.tx = tx; this.broker = broker; this.metrics = metrics;
        metrics.gauge("medicitas.outbox.due", jdbc, j -> j.queryForObject("SELECT count(*) FROM notification_outbox WHERE published_at IS NULL AND available_at <= now()", Long.class).doubleValue());
    }
    @Scheduled(fixedDelayString="${broker.publish-interval-ms:3000}")
    public void publish() {
        try (Channel ch = broker.channel()) {
            ch.confirmSelect();
            AtomicBoolean returned = new AtomicBoolean();
            ch.addReturnListener((ReturnListener) (code, text, exchange, key, props, body) -> returned.set(true));
            tx.executeWithoutResult(status -> {
                var rows = jdbc.queryForList("SELECT id, notification_id, attempt, traceparent FROM notification_outbox WHERE published_at IS NULL AND available_at <= now() ORDER BY id LIMIT 20 FOR UPDATE SKIP LOCKED");
                for (var row : rows) {
                    long id = ((Number)row.get("id")).longValue();
                    String body = "{\"eventId\":" + id + ",\"eventVersion\":1,\"notificationId\":" + row.get("notification_id") + ",\"attempt\":" + row.get("attempt") + "}";
                    var parent = TraceContext.extract((String) row.get("traceparent"));
                    var span = io.opentelemetry.api.GlobalOpenTelemetry.getTracer("medicitas.outbox").spanBuilder("notification.outbox.publish").setParent(parent).startSpan();
                    try (var scope = span.makeCurrent()) {
                        returned.set(false);
                        ch.basicPublish(BrokerConnection.EXCHANGE, BrokerConnection.KEY, true,
                            new AMQP.BasicProperties.Builder().deliveryMode(2).contentType("application/json").messageId(Long.toString(id)).headers(TraceContext.headers()).build(), body.getBytes(StandardCharsets.UTF_8));
                        ch.waitForConfirmsOrDie(3000);
                        if (returned.get()) throw new IllegalStateException("Evento sin ruta");
                        jdbc.update("UPDATE notification_outbox SET published_at=now() WHERE id=?", id);
                        metrics.counter("medicitas.outbox.published").increment();
                    } catch (Exception e) { span.setStatus(io.opentelemetry.api.trace.StatusCode.ERROR); throw new IllegalStateException("Publicación no confirmada", e); } finally { span.end(); }
                }
            });
        } catch (Exception e) {
            metrics.counter("medicitas.outbox.publish.errors").increment();
            LoggerFactory.getLogger(getClass()).warn("Publicación pendiente: {}", e.getClass().getSimpleName());
        }
    }
}
