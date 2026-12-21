package com.example.order_checkout.client;

import org.springframework.stereotype.Component;

/**
 * Pretend stock check. Always says "in stock" for now.
 * TODO: replace with a call to the Merchant/Product service.
 */
@Component
public class FakeStockClient {

    /** Takes the stock for this order. Returns false if there isn't enough. */
    public boolean reserve(String productId, String merchantId, int quantity) {
        return true;
    }
}
