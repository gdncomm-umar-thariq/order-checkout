package com.example.order_checkout.client;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

/** Pretend payment gateway. No real money moves. */
@Component
public class DummyPaymentGateway {

    public PaymentResult charge(BigDecimal amount, boolean simulateFailure) {
        if (simulateFailure) {
            return new PaymentResult(false, null, "Card declined (simulated)");
        }
        return new PaymentResult(true, "DUMMY-" + UUID.randomUUID(), null);
    }
}
