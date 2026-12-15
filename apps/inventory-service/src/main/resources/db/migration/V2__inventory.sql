CREATE TABLE IF NOT EXISTS product_inventory (
    id                 BIGSERIAL    PRIMARY KEY,
    sku                VARCHAR(120) NOT NULL UNIQUE,
    product_name       VARCHAR(255) NOT NULL,
    available          INTEGER      NOT NULL DEFAULT 0 CHECK (available >= 0),
    reserved           INTEGER      NOT NULL DEFAULT 0 CHECK (reserved >= 0),
    reorder_threshold  INTEGER      NOT NULL DEFAULT 10,
    created_at         TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at         TIMESTAMPTZ  NOT NULL DEFAULT now(),
    version            BIGINT       NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS idx_inv_sku ON product_inventory (sku);

CREATE TABLE IF NOT EXISTS inventory_reservations (
    id         BIGSERIAL    PRIMARY KEY,
    order_id   UUID         NOT NULL UNIQUE,
    sku        VARCHAR(120) NOT NULL,
    quantity   INTEGER      NOT NULL CHECK (quantity > 0),
    status     VARCHAR(16)  NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX IF NOT EXISTS idx_res_order_id ON inventory_reservations (order_id);

-- Seed default SKUs for demos
INSERT INTO product_inventory (sku, product_name, available, reserved, reorder_threshold)
VALUES
  ('SKU-001', 'Premium Widget Alpha',  500, 0, 50),
  ('SKU-002', 'Standard Component Beta', 1000, 0, 100),
  ('SKU-003', 'Enterprise Module Gamma',  200, 0, 20),
  ('SKU-004', 'Nexus Connector Delta',    750, 0, 75),
  ('SKU-005', 'Grid Processor Epsilon',   50,  0, 10)
ON CONFLICT (sku) DO NOTHING;
