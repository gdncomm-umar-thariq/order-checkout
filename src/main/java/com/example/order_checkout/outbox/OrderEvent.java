package com.example.order_checkout.outbox;

import com.example.order_checkout.entity.Order;

/**
 * What we tell other services about an order. Jackson turns it into the event's JSON.
 * notification-service reads the same field names, so change both together.
 */
public record OrderEvent(
        String orderNumber,
        String customerEmail,
        String customerName,
        String productName,
        int quantity,
        String total
) {

    public static OrderEvent from(Order order) {
        return new OrderEvent(
                order.getOrderNumber(),
                order.getCustomerEmail(),
                order.getCustomerName(),
                order.getProductName(),
                order.getQuantity(),
                order.getTotalAmount().toPlainString()
        );
    }
}
