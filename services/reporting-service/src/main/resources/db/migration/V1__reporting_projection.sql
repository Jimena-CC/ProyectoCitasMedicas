CREATE TABLE report_snapshot (
    id UUID PRIMARY KEY,
    range_from DATE NOT NULL,
    range_to DATE NOT NULL,
    captured_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ix_report_snapshot_captured ON report_snapshot(captured_at);
CREATE TABLE report_fact (
    snapshot_id UUID NOT NULL REFERENCES report_snapshot(id) ON DELETE CASCADE,
    kind CHAR(1) NOT NULL CHECK (kind IN ('A','S')),
    specialty_id BIGINT NOT NULL,
    specialty_name VARCHAR(250) NOT NULL,
    location_id BIGINT NOT NULL,
    location_name VARCHAR(250) NOT NULL,
    status VARCHAR(12) NOT NULL
);
CREATE INDEX ix_report_fact_snapshot ON report_fact(snapshot_id,kind);
CREATE TABLE report_catalog (
    snapshot_id UUID NOT NULL REFERENCES report_snapshot(id) ON DELETE CASCADE,
    kind CHAR(1) NOT NULL CHECK (kind IN ('S','L')),
    catalog_id BIGINT NOT NULL,
    PRIMARY KEY(snapshot_id,kind,catalog_id)
);
