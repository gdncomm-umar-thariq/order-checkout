package com.example.order_checkout.controller;

import com.example.order_checkout.dto.OrderResponse;
import com.example.order_checkout.dto.PayRequest;
import com.example.order_checkout.service.CheckoutService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class CheckoutController {

    private final CheckoutService checkoutService;

    /** Pays for a PENDING order with the dummy gateway. The body is optional. */
    @PostMapping("/{orderNumber}/pay")
    public OrderResponse pay(@PathVariable String orderNumber,
                             @RequestBody(required = false) PayRequest request) {
        boolean simulateFailure = request != null && request.shouldFail();
        return checkoutService.payOrder(orderNumber, simulateFailure);
    }
}
