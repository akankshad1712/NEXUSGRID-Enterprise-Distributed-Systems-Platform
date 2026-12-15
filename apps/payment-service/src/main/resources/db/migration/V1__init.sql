CREATE TABLE IF NOT EXISTS service_metadata (
    id         BIGSERIAL   PRIMARY KEY,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
