package com.example.order_checkout.entity;

import java.util.Set;

/**
 * Order status. Matches the Postgres enum type order_status (V1).
 *
 * Allowed moves:
 *   PENDING -> PAID -> CONFIRMED
 *   PENDING -> PAYMENT_FAILED
 *   PAID    -> REFUNDED   (stock ran out after payment)
 */
public enum OrderStatus {
    PENDING,
    PAID,
    CONFIRMED,
    PAYMENT_FAILED,
    REFUNDED;

    /** True if an order in this status may move to {@code next}. */
    public boolean canMoveTo(OrderStatus next) {
        return switch (this) {
            case PENDING -> Set.of(PAID, PAYMENT_FAILED).contains(next);
            case PAID -> Set.of(CONFIRMED, REFUNDED).contains(next);
            case CONFIRMED, PAYMENT_FAILED, REFUNDED -> false;
        };
    }
}
