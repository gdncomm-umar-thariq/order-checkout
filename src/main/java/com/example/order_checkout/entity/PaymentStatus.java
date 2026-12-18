package com.example.order_checkout.entity;

/** Payment attempt status. Matches the Postgres enum type payment_status (V1). */
public enum PaymentStatus {
    INITIATED,
    SUCCEEDED,
    FAILED,
    REFUNDED
}
