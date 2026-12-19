package com.example.order_checkout.dto;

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
) {}
