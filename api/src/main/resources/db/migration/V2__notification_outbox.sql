CREATE TABLE notification_outbox (
    id BIGSERIAL PRIMARY KEY,
    notification_id BIGINT NOT NULL REFERENCES notification(id),
    attempt SMALLINT NOT NULL,
    available_at TIMESTAMPTZ NOT NULL,
    published_at TIMESTAMPTZ,
    UNIQUE(notification_id, attempt)
);
CREATE INDEX ix_notification_outbox_due ON notification_outbox(available_at) WHERE published_at IS NULL;
CREATE FUNCTION medicitas_enqueue_notification() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF NEW.status = 'PENDING' THEN
        INSERT INTO notification_outbox(notification_id, attempt, available_at)
        VALUES (NEW.id, NEW.attempts, NEW.scheduled_for)
        ON CONFLICT (notification_id, attempt) DO NOTHING;
    END IF;
    RETURN NEW;
END;
$$;
CREATE TRIGGER notification_outbox_trigger AFTER INSERT OR UPDATE OF attempts, status, scheduled_for ON notification
FOR EACH ROW EXECUTE FUNCTION medicitas_enqueue_notification();
INSERT INTO notification_outbox(notification_id, attempt, available_at)
SELECT id, attempts, scheduled_for FROM notification WHERE status = 'PENDING'
ON CONFLICT DO NOTHING;
