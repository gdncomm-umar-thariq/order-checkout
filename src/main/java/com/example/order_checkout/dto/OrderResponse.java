package com.example.order_checkout.dto;

import com.example.order_checkout.entity.Order;

import java.math.BigDecimal;
import java.time.Instant;

public record OrderResponse(
        String orderNumber,
        String status,
        String productName,
        String merchantName,
        Integer quantity,
        BigDecimal unitPrice,
        BigDecimal subtotal,
        BigDecimal shipping,
        BigDecimal handlingFee,
        BigDecimal discount,
        BigDecimal total,
        String currency,
        Instant createdAt
) {

    private static final String CURRENCY = "INR";

    /** Copies the fields the customer may see from the entity. Id and idempotency key stay hidden. */
    public static OrderResponse from(Order order) {
        return new OrderResponse(
                order.getOrderNumber(),
                order.getStatus().name(),
                order.getProductName(),
                order.getMerchantName(),
                order.getQuantity(),
                order.getUnitPrice(),
                order.getSubtotalAmount(),
                order.getShippingAmount(),
                order.getHandlingFeeAmount(),
                order.getDiscountAmount(),
                order.getTotalAmount(),
                CURRENCY,
                order.getCreatedAt()
        );
    }
}
