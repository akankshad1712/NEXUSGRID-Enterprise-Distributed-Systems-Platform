CREATE TABLE IF NOT EXISTS payment_records (
    id               UUID         PRIMARY KEY,
    order_id         UUID         NOT NULL UNIQUE,
    customer_id      VARCHAR(120) NOT NULL,
    amount           NUMERIC(19,2) NOT NULL CHECK (amount > 0),
    status           VARCHAR(16)  NOT NULL,
    failure_reason   VARCHAR(256),
    idempotency_key  VARCHAR(256) NOT NULL,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uq_payment_order_id UNIQUE (order_id)
);

CREATE INDEX IF NOT EXISTS idx_payment_order_id  ON payment_records (order_id);
CREATE INDEX IF NOT EXISTS idx_payment_status     ON payment_records (status);
CREATE INDEX IF NOT EXISTS idx_payment_created_at ON payment_records (created_at DESC);
