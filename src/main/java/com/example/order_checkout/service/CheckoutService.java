package com.example.order_checkout.service;

import com.example.order_checkout.client.DummyPaymentGateway;
import com.example.order_checkout.client.FakeStockClient;
import com.example.order_checkout.client.PaymentResult;
import com.example.order_checkout.dto.OrderResponse;
import com.example.order_checkout.entity.Order;
import com.example.order_checkout.entity.OrderStatus;
import com.example.order_checkout.entity.OutboxEvent;
import com.example.order_checkout.entity.Payment;
import com.example.order_checkout.entity.PaymentStatus;
import com.example.order_checkout.exception.InvalidOrderStateException;
import com.example.order_checkout.exception.OrderNotFoundException;
import com.example.order_checkout.repository.OrderRepository;
import com.example.order_checkout.repository.OutboxEventRepository;
import com.example.order_checkout.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Pays for an order:
 *   PENDING -> PAID -> CONFIRMED   (payment ok, stock ok)
 *   PENDING -> PAID -> REFUNDED    (payment ok, stock ran out)
 *   PENDING -> PAYMENT_FAILED      (payment declined)
 */
@Service
@RequiredArgsConstructor
public class CheckoutService {

    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final DummyPaymentGateway paymentGateway;
    private final FakeStockClient stockClient;

    @Transactional
    public OrderResponse payOrder(String orderNumber, boolean simulateFailure) {
        Order order = orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new OrderNotFoundException(orderNumber));

        // Already paid (double click or retry): never charge twice, just return it
        if (order.getStatus() == OrderStatus.PAID
                || order.getStatus() == OrderStatus.CONFIRMED
                || order.getStatus() == OrderStatus.REFUNDED) {
            return OrderResponse.from(order);
        }
        if (order.getStatus() != OrderStatus.PENDING) {
            throw new InvalidOrderStateException(
                    "Order " + orderNumber + " cannot be paid, status is " + order.getStatus());
        }

        // 1. Charge the buyer
        PaymentResult result = paymentGateway.charge(order.getTotalAmount(), simulateFailure);

        Payment payment = new Payment();
        payment.setOrder(order);
        payment.setAmount(order.getTotalAmount());

        if (!result.success()) {
            payment.setStatus(PaymentStatus.FAILED);
            payment.setFailureReason(result.failureReason());
            paymentRepository.save(payment);
            order.changeStatus(OrderStatus.PAYMENT_FAILED);
            return OrderResponse.from(order);
        }

        payment.setStatus(PaymentStatus.SUCCEEDED);
        payment.setPaymentRef(result.paymentRef());
        paymentRepository.save(payment);
        order.changeStatus(OrderStatus.PAID);

        // 2. Take the stock only AFTER payment worked
        boolean inStock = stockClient.reserve(order.getProductId(), order.getMerchantId(), order.getQuantity());

        if (inStock) {
            order.changeStatus(OrderStatus.CONFIRMED);
            saveEvent(order, "order.confirmed");   // the success email goes out from this
        } else {
            payment.setStatus(PaymentStatus.REFUNDED);   // dummy refund
            order.changeStatus(OrderStatus.REFUNDED);
            saveEvent(order, "order.refunded");
        }

        // Order and payment changes are saved automatically when the transaction ends
        return OrderResponse.from(order);
    }

    /**
     * Writes an outbox row in the same transaction as the order change.
     * A scheduled job will send it to Kafka later.
     */
    private void saveEvent(Order order, String eventType) {
        OutboxEvent event = new OutboxEvent();
        event.setOrderId(order.getId());
        event.setEventType(eventType);
        event.setPayload("{"
                + "\"orderNumber\":\"" + escape(order.getOrderNumber()) + "\","
                + "\"customerEmail\":\"" + escape(order.getCustomerEmail()) + "\","
                + "\"customerName\":\"" + escape(order.getCustomerName()) + "\","
                + "\"productName\":\"" + escape(order.getProductName()) + "\","
                + "\"quantity\":" + order.getQuantity() + ","
                + "\"total\":\"" + order.getTotalAmount().toPlainString() + "\""
                + "}");
        outboxEventRepository.save(event);
    }

    /** Makes a text value safe to put inside JSON quotes. */
    private static String escape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
