ALTER TABLE notification_outbox ADD COLUMN outcome VARCHAR(16);
ALTER TABLE appointment_history ADD COLUMN traceparent VARCHAR(55);
CREATE TABLE appointment_event_outbox (
    id BIGINT PRIMARY KEY REFERENCES appointment_history(id),
    event_type VARCHAR(64) NOT NULL,
    payload JSONB NOT NULL,
    traceparent VARCHAR(55),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    published_at TIMESTAMPTZ
);
CREATE INDEX ix_appointment_events_pending ON appointment_event_outbox(id) WHERE published_at IS NULL;
CREATE FUNCTION medicitas_enqueue_appointment_event() RETURNS trigger LANGUAGE plpgsql AS $$
DECLARE event_key VARCHAR(64);
BEGIN
    event_key := CASE NEW.event
        WHEN 'BOOKING' THEN 'appointment.created.v1'
        WHEN 'RESCHEDULE' THEN 'appointment.rescheduled.v1'
        WHEN 'CANCELLATION' THEN 'appointment.cancelled.v1'
        WHEN 'ATTENDANCE' THEN 'appointment.attendance-recorded.v1'
    END;
    INSERT INTO appointment_event_outbox(id,event_type,payload,traceparent)
    VALUES (NEW.id,event_key,jsonb_build_object(
        'eventId',NEW.id,'eventVersion',1,'eventType',event_key,
        'appointmentId',NEW.appointment_id,'status',NEW.new_status,'occurredAt',NEW.event_at
    ),NEW.traceparent);
    RETURN NEW;
END;
$$;
CREATE TRIGGER appointment_event_outbox_trigger AFTER INSERT ON appointment_history
FOR EACH ROW EXECUTE FUNCTION medicitas_enqueue_appointment_event();
