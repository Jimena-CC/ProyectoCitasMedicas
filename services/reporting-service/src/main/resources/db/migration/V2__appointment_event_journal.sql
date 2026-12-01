CREATE TABLE appointment_event (
    event_id BIGINT PRIMARY KEY,
    appointment_id BIGINT NOT NULL,
    event_type VARCHAR(64) NOT NULL,
    status VARCHAR(12) NOT NULL,
    occurred_at TIMESTAMPTZ NOT NULL,
    received_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ix_report_event_type_time ON appointment_event(event_type,occurred_at);
