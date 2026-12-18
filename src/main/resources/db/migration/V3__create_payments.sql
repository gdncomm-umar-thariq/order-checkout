-- =====================================================================
-- V3: payments
-- Service : Order service
--
-- One row per payment attempt (dummy gateway).
-- A refund just changes the row's status to REFUNDED.
-- =====================================================================

CREATE TABLE payments (
    id               bigint        GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_id         bigint        NOT NULL REFERENCES orders (id),
    method           payment_method NOT NULL DEFAULT 'DUMMY',
    amount           numeric(12,2) NOT NULL CHECK (amount >= 0),
    status           payment_status NOT NULL,
    payment_ref      text          NULL,       -- reference from the dummy gateway
    failure_reason   text          NULL,
    created_at       timestamptz   NOT NULL DEFAULT now(),
    updated_at       timestamptz   NOT NULL DEFAULT now()
);

CREATE INDEX ix_payments_order ON payments (order_id);

-- Never charge an order twice: only one SUCCEEDED payment per order
CREATE UNIQUE INDEX uq_payments_one_success ON payments (order_id) WHERE status = 'SUCCEEDED';
