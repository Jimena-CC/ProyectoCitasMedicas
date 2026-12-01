ALTER TABLE notification ADD COLUMN traceparent varchar(55);
ALTER TABLE notification_outbox ADD COLUMN traceparent varchar(55);
CREATE OR REPLACE FUNCTION medicitas_enqueue_notification() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF NEW.status = 'PENDING' THEN
        INSERT INTO notification_outbox(notification_id, attempt, available_at, traceparent)
        VALUES (NEW.id, NEW.attempts, NEW.scheduled_for, NEW.traceparent)
        ON CONFLICT (notification_id, attempt) DO NOTHING;
    END IF;
    RETURN NEW;
END;
$$;
