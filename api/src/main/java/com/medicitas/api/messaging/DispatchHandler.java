package com.medicitas.api.messaging;

import com.medicitas.api.notification.NotificationService;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("broker-consumer")
public class DispatchHandler {
    private final JdbcTemplate jdbc;
    private final NotificationService service;
    public DispatchHandler(JdbcTemplate jdbc, NotificationService service) { this.jdbc=jdbc; this.service=service; }
    @Transactional
    public boolean dispatch(long id, int attempt) {
        var rows = jdbc.queryForList("SELECT id FROM notification WHERE id=? AND attempts=? AND status='PENDING' AND scheduled_for <= now() FOR UPDATE", id, attempt);
        if (rows.isEmpty()) return false;
        service.send(id);
        return true;
    }
}
