package com.example.order_checkout.client;

/** What the payment gateway answers. */
public record PaymentResult(boolean success, String paymentRef, String failureReason) {
}
