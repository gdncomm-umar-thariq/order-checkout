package com.example.order_checkout.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

/**
 * An event waiting to be sent to Kafka. Table: outbox_events (V4).
 * Saved in the same transaction as the order change; a scheduled job
 * sends rows where publishedAt is null, then sets publishedAt.
 */
@Entity
@Table(name = "outbox_events")
@Getter
@Setter
@NoArgsConstructor
public class OutboxEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** The Notification service uses this to skip duplicates. */
    @Column(name = "event_id", nullable = false, updatable = false, unique = true)
    private UUID eventId = UUID.randomUUID();

    /** Also used as the Kafka message key. */
    @Column(name = "order_id", nullable = false)
    private Long orderId;

    /** e.g. "order.confirmed" */
    @Column(name = "event_type", nullable = false)
    private String eventType;

    /** The event as a JSON string; stored in a jsonb column. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "payload", nullable = false, columnDefinition = "jsonb")
    private String payload;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    /** Null until the event has been sent to Kafka. */
    @Column(name = "published_at")
    private Instant publishedAt;
}
