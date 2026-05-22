-- V2: Create payments table

CREATE TABLE IF NOT EXISTS payments (
    id                  UUID        NOT NULL DEFAULT uuid_generate_v4() PRIMARY KEY,
    order_id            UUID        NOT NULL REFERENCES orders(id),
    payment_reference   VARCHAR(100) NOT NULL UNIQUE,
    payment_status      VARCHAR(20) NOT NULL DEFAULT 'INITIATED',
    gateway_response    TEXT,
    created_at          TIMESTAMP   NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMP   NOT NULL DEFAULT NOW()
);

-- Indexes
CREATE INDEX idx_payments_order_id ON payments (order_id);
CREATE UNIQUE INDEX idx_payments_reference ON payments (payment_reference);
CREATE INDEX idx_payments_status ON payments (payment_status);

-- Constraint: valid statuses
ALTER TABLE payments
    ADD CONSTRAINT chk_payment_status
    CHECK (payment_status IN ('INITIATED', 'PROCESSING', 'APPROVED', 'REJECTED', 'ERROR'));

COMMENT ON TABLE payments IS 'Payment transactions linked to orders';
COMMENT ON COLUMN payments.payment_reference IS 'Unique reference shared with payment gateway';
COMMENT ON COLUMN payments.gateway_response IS 'Raw JSON response from payment gateway';
