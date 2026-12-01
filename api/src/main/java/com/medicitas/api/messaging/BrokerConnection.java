package com.medicitas.api.messaging;

import com.rabbitmq.client.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import jakarta.annotation.PreDestroy;
import java.util.Map;

@Component
@Profile("broker")
public class BrokerConnection {
    static final String EXCHANGE = "medicitas.events";
    static final String KEY = "notification.dispatch.v1";
    static final String QUEUE = "medicitas.notifications.queue";
    static final String DLQ = "medicitas.notifications.dlq";
    private final ConnectionFactory factory = new ConnectionFactory();
    private Connection connection;
    public BrokerConnection(@Value("${broker.host:rabbitmq}") String host,
                            @Value("${broker.username}") String username,
                            @Value("${broker.password}") String password) {
        factory.setHost(host); factory.setUsername(username); factory.setPassword(password);
        factory.setConnectionTimeout(3000); factory.setRequestedHeartbeat(15);
        factory.setAutomaticRecoveryEnabled(false);
    }
    synchronized Channel channel() throws Exception {
        if (connection == null || !connection.isOpen()) connection = factory.newConnection();
        Channel ch = connection.createChannel();
        try {
            ch.exchangeDeclare(EXCHANGE, "topic", true);
            ch.exchangeDeclare("medicitas.dead", "direct", true);
            ch.queueDeclare("medicitas.reporting.appointments.dlq", true, false, false, Map.of());
            ch.queueBind("medicitas.reporting.appointments.dlq", "medicitas.dead", "reporting.appointment.dead");
            ch.queueDeclare("medicitas.reporting.appointments.queue", true, false, false, Map.of("x-queue-type", "quorum", "x-delivery-limit", 5,
                "x-dead-letter-exchange", "medicitas.dead", "x-dead-letter-routing-key", "reporting.appointment.dead"));
            ch.queueBind("medicitas.reporting.appointments.queue", EXCHANGE, "appointment.*.v1");
            ch.queueDeclare(DLQ, true, false, false, Map.of());
            ch.queueBind(DLQ, "medicitas.dead", "notification.dead");
            ch.queueDeclare(QUEUE, true, false, false, Map.of("x-queue-type", "quorum", "x-delivery-limit", 5,
                "x-dead-letter-exchange", "medicitas.dead", "x-dead-letter-routing-key", "notification.dead"));
            ch.queueBind(QUEUE, EXCHANGE, KEY);
            return ch;
        } catch (Exception e) { ch.abort(); throw e; }
    }
    @PreDestroy public synchronized void close() throws Exception { if (connection != null && connection.isOpen()) connection.close(); }
}
