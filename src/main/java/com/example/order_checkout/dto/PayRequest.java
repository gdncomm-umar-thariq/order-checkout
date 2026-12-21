package com.example.order_checkout.dto;

/**
 * Body for the pay call. Optional.
 * simulateFailure = true makes the dummy gateway decline, so you can test the failure path.
 */
public record PayRequest(Boolean simulateFailure) {

    public boolean shouldFail() {
        return Boolean.TRUE.equals(simulateFailure);
    }
}
