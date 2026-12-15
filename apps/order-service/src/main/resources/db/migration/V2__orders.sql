CREATE TABLE IF NOT EXISTS orders (
    id                  UUID         PRIMARY KEY,
    customer_id         VARCHAR(120) NOT NULL,
    sku                 VARCHAR(120) NOT NULL,
    quantity            INTEGER      NOT NULL CHECK (quantity > 0),
    amount              NUMERIC(19,2) NOT NULL CHECK (amount > 0),
    status              VARCHAR(32)  NOT NULL,
    idempotency_key     VARCHAR(128) NOT NULL,
    cancellation_reason VARCHAR(256),
    created_at          TIMESTAMPTZ  NOT NULL,
    updated_at          TIMESTAMPTZ  NOT NULL,
    version             BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT uq_orders_idempotency_key UNIQUE (idempotency_key)
);

CREATE INDEX IF NOT EXISTS idx_orders_customer_id ON orders (customer_id);
CREATE INDEX IF NOT EXISTS idx_orders_status       ON orders (status);
CREATE INDEX IF NOT EXISTS idx_orders_created_at   ON orders (created_at DESC);
