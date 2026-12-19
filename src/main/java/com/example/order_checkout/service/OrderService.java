package com.example.order_checkout.service;

import com.example.order_checkout.dto.CreateOrderRequest;
import com.example.order_checkout.dto.OrderResponse;
import com.example.order_checkout.entity.Order;
import com.example.order_checkout.exception.OrderNotFoundException;
import com.example.order_checkout.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class OrderService {

    private static final String CURRENCY = "INR";

    // TODO: replace with ProductClient once the Product/Merchant services are ready
    private static final String FAKE_PRODUCT_NAME = "Demo Phone";
    private static final String FAKE_MERCHANT_NAME = "Demo Store";
    private static final BigDecimal FAKE_UNIT_PRICE = new BigDecimal("19999.00");

    private final OrderRepository orderRepository;

    /**
     * Buy Now: saves a new PENDING order.
     * If the same idempotency key comes again (double click, retry),
     * returns the order that was already made instead of a second one.
     */
    @Transactional
    public OrderResponse createOrder(CreateOrderRequest request, String idempotencyKey, String userId) {
        Optional<Order> existing = orderRepository.findByIdempotencyKey(idempotencyKey);
        if (existing.isPresent()) {
            return toResponse(existing.get());
        }

        Order order = new Order();
        order.setIdempotencyKey(idempotencyKey);
        order.setUserId(userId); // null for a guest

        // Buyer
        order.setCustomerEmail(request.customerEmail().trim().toLowerCase(Locale.ROOT));
        order.setCustomerName(request.customerName().trim());
        order.setCustomerPhone(request.customerPhone().trim());

        // Shipping address
        order.setShipAddressLine1(request.shipLine1().trim());
        order.setShipAddressLine2(request.shipLine2());
        order.setShipCity(request.shipCity().trim());
        order.setShipState(request.shipState().trim());
        order.setShipPincode(request.shipPincode().trim());

        // Product (fake for now; the price is NEVER taken from the request)
        order.setProductId(request.productId());
        order.setMerchantId(request.merchantId());
        order.setProductName(FAKE_PRODUCT_NAME);
        order.setMerchantName(FAKE_MERCHANT_NAME);
        order.setUnitPrice(FAKE_UNIT_PRICE);
        order.setQuantity(request.quantity());

        // Money: subtotal = price x quantity; total = subtotal + shipping + handling - discount
        BigDecimal subtotal = FAKE_UNIT_PRICE.multiply(BigDecimal.valueOf(request.quantity()));
        order.setSubtotalAmount(subtotal);
        order.setTotalAmount(subtotal
                .add(order.getShippingAmount())
                .add(order.getHandlingFeeAmount())
                .subtract(order.getDiscountAmount()));

        // saveAndFlush so the database makes the order number right away
        Order saved = orderRepository.saveAndFlush(order);
        return toResponse(saved);
    }

    /** Order detail page. */
    @Transactional(readOnly = true)
    public OrderResponse getOrder(String orderNumber) {
        Order order = orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new OrderNotFoundException(orderNumber));
        return toResponse(order);
    }

    /** Order history for a logged-in user, newest first. */
    @Transactional(readOnly = true)
    public List<OrderResponse> getOrdersForUser(String userId) {
        return orderRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    /** Order history for a guest (email already verified by OTP), newest first. */
    @Transactional(readOnly = true)
    public List<OrderResponse> getOrdersForEmail(String email) {
        return orderRepository.findByCustomerEmailOrderByCreatedAtDesc(email.trim().toLowerCase(Locale.ROOT))
                .stream()
                .map(this::toResponse)
                .toList();
    }

    /** Copies the fields the customer may see from the entity into the response. */
    private OrderResponse toResponse(Order order) {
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
