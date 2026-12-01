package com.medicitas.api.messaging;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.OffsetDateTime;
@Service
public class AppointmentEventStore {
    private final JdbcTemplate jdbc;
    public AppointmentEventStore(JdbcTemplate jdbc){this.jdbc=jdbc;}
    @Transactional public boolean record(AppointmentEvent event){
        return jdbc.update("INSERT INTO appointment_event(event_id,appointment_id,event_type,status,occurred_at) VALUES (?,?,?,?,?) ON CONFLICT (event_id) DO NOTHING",event.eventId(),event.appointmentId(),event.eventType(),event.status(),OffsetDateTime.parse(event.occurredAt()))==1;
    }
}
