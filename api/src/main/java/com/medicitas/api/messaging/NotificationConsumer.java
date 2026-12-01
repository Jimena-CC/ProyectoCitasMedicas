package com.medicitas.api.messaging;

import com.rabbitmq.client.*;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.slf4j.LoggerFactory;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

@Component
@Profile("broker-consumer")
public class NotificationConsumer {
    private static final Pattern EVENT = Pattern.compile("\\{\"eventId\":([0-9]+),\"eventVersion\":1,\"notificationId\":([0-9]+),\"attempt\":([0-9]+)\\}");
    private final BrokerConnection broker;
    private final DispatchHandler handler;
    private final MeterRegistry metrics;
    public NotificationConsumer(BrokerConnection broker, DispatchHandler handler, MeterRegistry metrics) { this.broker=broker; this.handler=handler; this.metrics=metrics; }
    @Scheduled(fixedDelayString="${broker.consume-interval-ms:1000}")
    public void consume() {
        try (Channel ch = broker.channel()) {
            for (int i=0; i<20; i++) {
                GetResponse msg = ch.basicGet(BrokerConnection.QUEUE, false);
                if (msg == null) return;
                long tag=msg.getEnvelope().getDeliveryTag();
                var m=EVENT.matcher(new String(msg.getBody(), StandardCharsets.UTF_8));
                if (!m.matches()) { ch.basicReject(tag,false); metrics.counter("medicitas.notification.invalid").increment(); continue; }
                long id; int attempt;
                try { id=Long.parseLong(m.group(2)); attempt=Integer.parseInt(m.group(3)); }
                catch (NumberFormatException e) { ch.basicReject(tag,false); metrics.counter("medicitas.notification.invalid").increment(); continue; }
                try {
                    boolean processed=handler.dispatch(id,attempt);
                    ch.basicAck(tag,false);
                    metrics.counter("medicitas.notification.dispatch", "result", processed?"processed":"ignored").increment();
                } catch (Exception e) {
                    ch.basicNack(tag,false,true);
                    metrics.counter("medicitas.notification.dispatch", "result", "error").increment();
                    return;
                }
            }
        } catch (Exception e) { LoggerFactory.getLogger(getClass()).warn("Consumo no disponible: {}", e.getClass().getSimpleName()); }
    }
}
