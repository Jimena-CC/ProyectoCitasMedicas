package com.medicitas.api.messaging;

import com.rabbitmq.client.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import jakarta.annotation.PreDestroy;
import java.util.Map;

@Component
public class BrokerConnection {
    static final String EXCHANGE = "medicitas.events";
    static final String QUEUE = "medicitas.reporting.appointments.queue";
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
            return ch;
        } catch (Exception e) { ch.abort(); throw e; }
    }
    @PreDestroy public synchronized void close() throws Exception { if (connection != null && connection.isOpen()) connection.close(); }
}
