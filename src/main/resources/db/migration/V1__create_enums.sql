-- =====================================================================
-- V1: Enum types
-- Service : Order service
--
-- Fixed value lists used by later tables. The database rejects any
-- other value (e.g. a typo like 'CONFIRMD').
-- Allowed status MOVES are still checked in Java (OrderStatus enum).
-- To add a value later, write a new migration:
--   ALTER TYPE order_status ADD VALUE 'SHIPPED';
-- =====================================================================

-- PENDING -> PAID -> CONFIRMED
-- PENDING -> PAYMENT_FAILED
-- PAID    -> REFUNDED   (stock ran out after payment)
CREATE TYPE order_status AS ENUM ('PENDING', 'PAID', 'CONFIRMED', 'PAYMENT_FAILED', 'REFUNDED');

-- One payment attempt; a refund sets the attempt to REFUNDED
CREATE TYPE payment_status AS ENUM ('INITIATED', 'SUCCEEDED', 'FAILED', 'REFUNDED');

-- Payment is simulated in this project
CREATE TYPE payment_method AS ENUM ('DUMMY');
