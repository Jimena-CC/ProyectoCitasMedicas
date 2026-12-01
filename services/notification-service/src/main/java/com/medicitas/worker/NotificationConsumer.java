package com.medicitas.worker;

import com.rabbitmq.client.*;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.slf4j.LoggerFactory;
import tools.jackson.databind.json.JsonMapper;

@Component
@Profile("broker-consumer")
public class NotificationConsumer {
    private final BrokerConnection broker;
    private final DispatchHandler handler;
    private final MeterRegistry metrics;
    private final JsonMapper json;
    public NotificationConsumer(BrokerConnection broker, DispatchHandler handler, MeterRegistry metrics, JsonMapper json) { this.broker=broker; this.handler=handler; this.metrics=metrics; this.json=json; }
    @Scheduled(fixedDelayString="${broker.consume-interval-ms:1000}")
    public void consume() {
        try (Channel ch = broker.channel()) {
            for (int i=0; i<20; i++) {
                GetResponse msg = ch.basicGet(BrokerConnection.QUEUE, false);
                if (msg == null) return;
                long tag=msg.getEnvelope().getDeliveryTag();
                DispatchEvent event;
                try { event=json.readValue(msg.getBody(),DispatchEvent.class); }
                catch (Exception e) { ch.basicReject(tag,false); metrics.counter("medicitas.notification.invalid").increment(); continue; }
                if(event==null||!event.valid()) { ch.basicReject(tag,false); metrics.counter("medicitas.notification.invalid").increment(); continue; }
                var headers=msg.getProps().getHeaders();
                Object traceparent=headers==null?null:headers.get("traceparent");
                var span=io.opentelemetry.api.GlobalOpenTelemetry.getTracer("medicitas.notification").spanBuilder("notification.dispatch").setParent(TraceContext.extract(traceparent==null?null:traceparent.toString())).startSpan();
                try (var scope=span.makeCurrent()) {
                    String result=handler.dispatch(event.eventId(),event.notificationId(),event.attempt());
                    ch.basicAck(tag,false);
                    metrics.counter("medicitas.notification.dispatch", "result", result).increment();
                } catch (Exception e) {
                    span.setStatus(io.opentelemetry.api.trace.StatusCode.ERROR);
                    ch.basicNack(tag,false,true);
                    metrics.counter("medicitas.notification.dispatch", "result", "error").increment();
                    return;
                } finally { span.end(); }
            }
        } catch (Exception e) { LoggerFactory.getLogger(getClass()).warn("Consumo no disponible: {}", e.getClass().getSimpleName()); }
    }
}
