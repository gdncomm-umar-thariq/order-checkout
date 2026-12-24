package com.example.order_checkout.service;

import com.example.order_checkout.dto.CreateOrderRequest;
import com.example.order_checkout.dto.OrderResponse;
import com.example.order_checkout.entity.Order;
import com.example.order_checkout.entity.OrderStatus;
import com.example.order_checkout.exception.OrderNotFoundException;
import com.example.order_checkout.repository.OrderRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Tests creating and reading orders on their own: no Spring and no database. */
@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    private static final String KEY = "test-key";

    @Mock
    private OrderRepository orderRepository;

    @InjectMocks
    private OrderService orderService;

    // ---- createOrder (Buy Now) ----

    @Test
    void createsPendingOrderForLoggedInUser() {
        givenSaveWorks();

        OrderResponse response = orderService.createOrder(request("umar@example.com", 2), KEY, "1");

        assertThat(response.status()).isEqualTo("PENDING");

        Order saved = savedOrder();
        assertThat(saved.getStatus()).isEqualTo(OrderStatus.PENDING);
        assertThat(saved.getUserId()).isEqualTo("1");
        assertThat(saved.getIdempotencyKey()).isEqualTo(KEY);
    }

    @Test
    void guestOrderHasNoUserId() {
        givenSaveWorks();

        orderService.createOrder(request("umar@example.com", 1), KEY, null);

        assertThat(savedOrder().getUserId()).isNull();
    }

    /** Double click or retry: we get the first order back, even if the quantity is different. */
    @Test
    void sameKeyReturnsSameOrder() {
        Order first = order("ORD-1", 2);
        when(orderRepository.findByIdempotencyKey(KEY)).thenReturn(Optional.of(first));

        OrderResponse response = orderService.createOrder(request("umar@example.com", 5), KEY, null);

        assertThat(response.orderNumber()).isEqualTo("ORD-1");
        assertThat(response.quantity()).isEqualTo(2);
        verify(orderRepository, never()).saveAndFlush(any(Order.class));
    }

    /** Guest history looks orders up by email, so it must always be saved the same way. */
    @Test
    void savesEmailInLowercase() {
        givenSaveWorks();

        orderService.createOrder(request(" Umar@Example.COM ", 1), KEY, null);

        assertThat(savedOrder().getCustomerEmail()).isEqualTo("umar@example.com");
    }

    /** Runs three times: quantity, then the total we expect. */
    @ParameterizedTest
    @CsvSource({"1, 19999.00", "2, 39998.00", "10, 199990.00"})
    void totalIsPriceTimesQuantity(int quantity, BigDecimal expected) {
        givenSaveWorks();

        orderService.createOrder(request("umar@example.com", quantity), KEY, null);

        Order saved = savedOrder();
        assertThat(saved.getSubtotalAmount()).isEqualByComparingTo(expected);
        assertThat(saved.getTotalAmount()).isEqualByComparingTo(expected);
    }

    // ---- getOrder (detail page) ----

    @Test
    void findsOrderByOrderNumber() {
        when(orderRepository.findByOrderNumber("ORD-1")).thenReturn(Optional.of(order("ORD-1", 2)));

        assertThat(orderService.getOrder("ORD-1").orderNumber()).isEqualTo("ORD-1");
    }

    @Test
    void throwsWhenOrderDoesNotExist() {
        when(orderRepository.findByOrderNumber("ORD-NOPE")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.getOrder("ORD-NOPE"))
                .isInstanceOf(OrderNotFoundException.class)
                .hasMessageContaining("ORD-NOPE");
    }

    // ---- Order history ----

    @Test
    void returnsOrdersOfUserInTheSameOrder() {
        when(orderRepository.findByUserIdOrderByCreatedAtDesc("1"))
                .thenReturn(List.of(order("ORD-2", 1), order("ORD-1", 1)));

        assertThat(orderService.getOrdersForUser("1"))
                .extracting(OrderResponse::orderNumber)
                .containsExactly("ORD-2", "ORD-1");
    }

    @Test
    void findsGuestOrdersWhateverTheEmailCase() {
        when(orderRepository.findByCustomerEmailOrderByCreatedAtDesc("umar@example.com"))
                .thenReturn(List.of(order("ORD-1", 1)));

        assertThat(orderService.getOrdersForEmail(" Umar@Example.com "))
                .extracting(OrderResponse::orderNumber)
                .containsExactly("ORD-1");
    }

    // ---- Helpers ----

    /** The mock "database" gives back the order it was asked to save. */
    private void givenSaveWorks() {
        when(orderRepository.saveAndFlush(any(Order.class))).thenAnswer(returnsFirstArg());
    }

    private Order savedOrder() {
        ArgumentCaptor<Order> captor = ArgumentCaptor.forClass(Order.class);
        verify(orderRepository).saveAndFlush(captor.capture());
        return captor.getValue();
    }

    private static CreateOrderRequest request(String email, int quantity) {
        return new CreateOrderRequest("P1", "M1", quantity, email, "Umar", "9876543210",
                "12 MG Road", null, "Bengaluru", "Karnataka", "560001");
    }

    private static Order order(String orderNumber, int quantity) {
        Order order = new Order();
        order.setOrderNumber(orderNumber);
        order.setQuantity(quantity);
        return order;
    }
}
