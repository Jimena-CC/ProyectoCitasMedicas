CREATE TABLE IF NOT EXISTS dispatch_receipt (
  event_id BIGINT PRIMARY KEY,
  notification_id BIGINT NOT NULL,
  attempt INTEGER NOT NULL,
  result VARCHAR(20) NOT NULL,
  completed_at TIMESTAMPTZ
);
