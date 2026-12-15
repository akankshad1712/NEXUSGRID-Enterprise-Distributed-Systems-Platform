-- Transactional outbox table for order-service.
-- Written atomically with order rows to guarantee at-least-once Kafka delivery.
CREATE TABLE IF NOT EXISTS outbox_events (
    id            UUID        PRIMARY KEY,
    topic         VARCHAR(128) NOT NULL,
    aggregate_id  VARCHAR(128) NOT NULL,
    event_type    VARCHAR(128) NOT NULL,
    payload       TEXT         NOT NULL,
    published     BOOLEAN      NOT NULL DEFAULT FALSE,
    attempts      INTEGER      NOT NULL DEFAULT 0,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    published_at  TIMESTAMPTZ,
    last_error    VARCHAR(512)
);

-- Partial index — the publisher only reads unpublished rows ordered by age.
CREATE INDEX IF NOT EXISTS idx_outbox_unpublished
    ON outbox_events (created_at ASC)
    WHERE published = FALSE;

-- Full index for the JPQL query that guards against high-attempt poison pills.
CREATE INDEX IF NOT EXISTS idx_outbox_published_created
    ON outbox_events (published, created_at);
