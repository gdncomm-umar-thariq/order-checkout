-- =====================================================================
-- V2: orders
-- Service : Order service
--
-- One order = one product (any quantity, 1 to 10).
-- Buyer, address, product and prices are copied in at order time, so
-- old orders never change when a profile or a price changes later.
--
-- status uses the order_status enum from V1:
--   PENDING -> PAID -> CONFIRMED
--   PENDING -> PAYMENT_FAILED
--   PAID    -> REFUNDED          (stock ran out after payment)
-- Allowed moves are checked in Java (OrderStatus enum).
-- =====================================================================

CREATE SEQUENCE order_number_seq;

CREATE TABLE orders (
    id                   bigint        GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_number         text          NOT NULL UNIQUE
                                       DEFAULT 'ORD-' || to_char(now(), 'YYYYMMDD')
                                               || '-' || lpad(nextval('order_number_seq')::text, 8, '0'),
    idempotency_key      text          NOT NULL UNIQUE,   -- stops double orders on retry
    user_id              text          NULL,              -- NULL = guest
    status               order_status  NOT NULL DEFAULT 'PENDING',

    -- Buyer (email is saved in lowercase by the app)
    customer_email       text          NOT NULL CHECK (customer_email = lower(customer_email)),
    customer_name        text          NOT NULL,
    customer_phone       text          NOT NULL,

    -- Shipping address
    ship_address_line1   text          NOT NULL,
    ship_address_line2   text          NULL,
    ship_city            text          NOT NULL,
    ship_state           text          NOT NULL,
    ship_pincode         text          NOT NULL,

    -- Product
    product_id           text          NOT NULL,
    merchant_id          text          NOT NULL,
    product_name         text          NOT NULL,
    variant              text          NULL,              -- e.g. '4/64 GB, Black'
    product_image_url    text          NULL,
    merchant_name        text          NOT NULL,
    unit_price           numeric(12,2) NOT NULL CHECK (unit_price >= 0),
    quantity             int           NOT NULL CHECK (quantity BETWEEN 1 AND 10),

    -- Price breakdown
    subtotal_amount      numeric(12,2) NOT NULL,          -- unit_price * quantity
    shipping_amount      numeric(12,2) NOT NULL DEFAULT 0,
    handling_fee_amount  numeric(12,2) NOT NULL DEFAULT 0,
    discount_amount      numeric(12,2) NOT NULL DEFAULT 0,
    total_amount         numeric(12,2) NOT NULL,          -- what the buyer pays

    version              int           NOT NULL DEFAULT 0,   -- JPA @Version
    created_at           timestamptz   NOT NULL DEFAULT now(),
    updated_at           timestamptz   NOT NULL DEFAULT now(), -- JPA @UpdateTimestamp

    -- Safety net: the money must add up
    CHECK (subtotal_amount = unit_price * quantity),
    CHECK (total_amount = subtotal_amount + shipping_amount + handling_fee_amount - discount_amount)
);

-- Order history page: by email or by user, newest first
CREATE INDEX ix_orders_email   ON orders (customer_email, created_at DESC);
CREATE INDEX ix_orders_user    ON orders (user_id, created_at DESC);
