package com.example.order_checkout.controller;

import com.example.order_checkout.dto.CreateOrderRequest;
import com.example.order_checkout.dto.OrderResponse;
import com.example.order_checkout.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    /** Buy Now: creates a PENDING order. Returns 201 Created. */
    @PostMapping
    public ResponseEntity<OrderResponse> createOrder(
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody CreateOrderRequest request) {
        // userId is null for now (guest). It will come from the login token later.
        OrderResponse response = orderService.createOrder(request, idempotencyKey, null);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /** Order detail page: one order by its order number. */
    @GetMapping("/{orderNumber}")
    public OrderResponse getOrder(@PathVariable String orderNumber) {
        return orderService.getOrder(orderNumber);
    }
}
