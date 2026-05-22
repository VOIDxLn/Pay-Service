-- V1: Create orders table
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

CREATE TABLE IF NOT EXISTS orders (
    id                      UUID            NOT NULL DEFAULT uuid_generate_v4() PRIMARY KEY,
    customer_id             UUID            NOT NULL,
    total_amount            DECIMAL(12, 2)  NOT NULL CHECK (total_amount > 0),
    description             VARCHAR(255)    NOT NULL,
    status                  VARCHAR(20)     NOT NULL DEFAULT 'PENDING',
    created_at              TIMESTAMP       NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMP       NOT NULL DEFAULT NOW(),
    reservation_expiration  TIMESTAMP,
    version                 BIGINT          NOT NULL DEFAULT 0
);

-- Indexes for common query patterns
CREATE INDEX idx_orders_customer_id ON orders (customer_id);
CREATE INDEX idx_orders_status ON orders (status);
CREATE INDEX idx_orders_reservation_expiration ON orders (reservation_expiration)
    WHERE status = 'RESERVED';

-- Constraint: valid statuses
ALTER TABLE orders
    ADD CONSTRAINT chk_order_status
    CHECK (status IN ('PENDING', 'RESERVED', 'PAID', 'FAILED', 'CANCELLED', 'EXPIRED'));

COMMENT ON TABLE orders IS 'Purchase orders managed by the payment microservice';
COMMENT ON COLUMN orders.version IS 'Optimistic locking version (Hibernate)';
COMMENT ON COLUMN orders.reservation_expiration IS 'TTL for slot reservation (Redis-backed)';
