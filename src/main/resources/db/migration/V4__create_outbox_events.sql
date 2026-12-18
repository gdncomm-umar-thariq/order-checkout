-- =====================================================================
-- V4: outbox_events
-- Service : Order service
--
-- Saved in the same transaction as the order update. A scheduled job
-- reads rows where published_at IS NULL, sends them to Kafka, then sets
-- published_at. This way no confirmation email is ever lost.
-- =====================================================================

CREATE TABLE outbox_events (
    id            bigint      GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    event_id      uuid        NOT NULL UNIQUE DEFAULT gen_random_uuid(),  -- Notification service dedupes on this
    order_id      bigint      NOT NULL,      -- also the Kafka message key
    event_type    text        NOT NULL,      -- e.g. order.confirmed
    payload       jsonb       NOT NULL,      -- the event JSON
    created_at    timestamptz NOT NULL DEFAULT now(),
    published_at  timestamptz NULL           -- NULL = not sent yet
);

CREATE INDEX ix_outbox_unpublished ON outbox_events (created_at) WHERE published_at IS NULL;
