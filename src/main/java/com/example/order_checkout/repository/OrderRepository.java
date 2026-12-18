package com.example.order_checkout.repository;

import com.example.order_checkout.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {

    Optional<Order> findByOrderNumber(String orderNumber);

    Optional<Order> findByIdempotencyKey(String idempotencyKey);

    List<Order> findByUserIdOrderByCreatedAtDesc(String userId);

    List<Order> findByCustomerEmailOrderByCreatedAtDesc(String customerEmail);

}
