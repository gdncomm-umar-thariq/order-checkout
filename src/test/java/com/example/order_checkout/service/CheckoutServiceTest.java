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
import com.example.order_checkout.outbox.OrderEvent;
import com.example.order_checkout.repository.OrderRepository;
import com.example.order_checkout.repository.OutboxEventRepository;
import com.example.order_checkout.repository.PaymentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Tests the pay flow on its own: no Spring, no database, no Kafka.
 * Everything CheckoutService talks to is a mock, so each test decides what it answers.
 */
@ExtendWith(MockitoExtension.class)
class CheckoutServiceTest {

    private static final String ORDER_NUMBER = "ORD-20261224-00000001";
    private static final BigDecimal TOTAL = new BigDecimal("39998.00");

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private PaymentRepository paymentRepository;
    @Mock
    private OutboxEventRepository outboxEventRepository;
    @Mock
    private DummyPaymentGateway paymentGateway;
    @Mock
    private FakeStockClient stockClient;

    /** Real, not a mock: we want to check the JSON it makes. */
    private final ObjectMapper objectMapper = new ObjectMapper();

    private CheckoutService checkoutService;

    /** Before each test: build the real service with the mocks above. */
    @BeforeEach
    void setUp() {
        checkoutService = new CheckoutService(orderRepository, paymentRepository, outboxEventRepository,
                paymentGateway, stockClient, objectMapper);
    }

    @Test
    void confirmsOrderWhenPaymentAndStockAreOk() {
        givenOrder(OrderStatus.PENDING);
        givenPaymentSucceeds();
        givenStock(true);

        OrderResponse response = checkoutService.payOrder(ORDER_NUMBER, false);

        assertThat(response.status()).isEqualTo("CONFIRMED");

        Payment payment = savedPayment();
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.SUCCEEDED);
        assertThat(payment.getAmount()).isEqualByComparingTo(TOTAL);
        assertThat(payment.getPaymentRef()).isEqualTo("DUMMY-123");

        OutboxEvent event = savedEvent();
        assertThat(event.getEventType()).isEqualTo("order.confirmed");
        assertThat(event.getOrderId()).isEqualTo(1L);
        assertThat(event.getPayload()).contains(ORDER_NUMBER, "umar@example.com", "39998.00");
    }

    /** A line break, tab or quote in a name must not break the event JSON. */
    @Test
    void writesValidJsonWhenNameHasSpecialCharacters() {
        String name = "Umar\n\"Tech\"\tThariq \\";
        givenOrder(OrderStatus.PENDING).setCustomerName(name);
        givenPaymentSucceeds();
        givenStock(true);

        checkoutService.payOrder(ORDER_NUMBER, false);

        // Read the JSON back: we must get exactly the same name
        OrderEvent event = objectMapper.readValue(savedEvent().getPayload(), OrderEvent.class);
        assertThat(event.customerName()).isEqualTo(name);
    }

    @Test
    void refundsPaymentWhenStockRunsOut() {
        givenOrder(OrderStatus.PENDING);
        givenPaymentSucceeds();
        givenStock(false);

        OrderResponse response = checkoutService.payOrder(ORDER_NUMBER, false);

        assertThat(response.status()).isEqualTo("REFUNDED");
        assertThat(savedPayment().getStatus()).isEqualTo(PaymentStatus.REFUNDED);
        assertThat(savedEvent().getEventType()).isEqualTo("order.refunded");
    }

    @Test
    void failsOrderWhenCardIsDeclined() {
        givenOrder(OrderStatus.PENDING);
        when(paymentGateway.charge(TOTAL, true))
                .thenReturn(new PaymentResult(false, null, "Card declined"));

        OrderResponse response = checkoutService.payOrder(ORDER_NUMBER, true);

        assertThat(response.status()).isEqualTo("PAYMENT_FAILED");

        Payment payment = savedPayment();
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.FAILED);
        assertThat(payment.getFailureReason()).isEqualTo("Card declined");

        // No stock is taken and no email goes out
        verifyNoInteractions(stockClient, outboxEventRepository);
    }

    /** Double click or retry. Runs three times, once for each status. */
    @ParameterizedTest
    @EnumSource(value = OrderStatus.class, names = {"PAID", "CONFIRMED", "REFUNDED"})
    void neverChargesTwice(OrderStatus status) {
        givenOrder(status);

        OrderResponse response = checkoutService.payOrder(ORDER_NUMBER, false);

        assertThat(response.status()).isEqualTo(status.name());
        verifyNoInteractions(paymentGateway, paymentRepository, stockClient, outboxEventRepository);
    }

    @Test
    void rejectsOrderWhosePaymentAlreadyFailed() {
        givenOrder(OrderStatus.PAYMENT_FAILED);

        assertThatThrownBy(() -> checkoutService.payOrder(ORDER_NUMBER, false))
                .isInstanceOf(InvalidOrderStateException.class)
                .hasMessageContaining("PAYMENT_FAILED");

        verifyNoInteractions(paymentGateway);
    }

    @Test
    void throwsWhenOrderDoesNotExist() {
        when(orderRepository.findByOrderNumber("ORD-NOPE")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> checkoutService.payOrder("ORD-NOPE", false))
                .isInstanceOf(OrderNotFoundException.class)
                .hasMessageContaining("ORD-NOPE");

        verifyNoInteractions(paymentGateway);
    }

    // ---- Helpers: set up what the mocks answer ----

    private Order givenOrder(OrderStatus status) {
        Order order = orderIn(status);
        when(orderRepository.findByOrderNumber(ORDER_NUMBER)).thenReturn(Optional.of(order));
        return order;
    }

    private void givenPaymentSucceeds() {
        when(paymentGateway.charge(TOTAL, false)).thenReturn(new PaymentResult(true, "DUMMY-123", null));
    }

    private void givenStock(boolean inStock) {
        when(stockClient.reserve("P1", "M1", 2)).thenReturn(inStock);
    }

    /** An order in the given status, reached only through allowed moves. */
    private static Order orderIn(OrderStatus status) {
        Order order = new Order(); // starts as PENDING
        order.setId(1L);
        order.setOrderNumber(ORDER_NUMBER);
        order.setCustomerEmail("umar@example.com");
        order.setCustomerName("Umar");
        order.setProductId("P1");
        order.setMerchantId("M1");
        order.setProductName("Demo Phone");
        order.setQuantity(2);
        order.setTotalAmount(TOTAL);

        if (status == OrderStatus.CONFIRMED || status == OrderStatus.REFUNDED) {
            order.changeStatus(OrderStatus.PAID);
        }
        if (status != OrderStatus.PENDING) {
            order.changeStatus(status);
        }
        return order;
    }

    // ---- Helpers: catch what the service saved ----

    private Payment savedPayment() {
        ArgumentCaptor<Payment> captor = ArgumentCaptor.forClass(Payment.class);
        verify(paymentRepository).save(captor.capture());
        return captor.getValue();
    }

    private OutboxEvent savedEvent() {
        ArgumentCaptor<OutboxEvent> captor = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(outboxEventRepository).save(captor.capture());
        return captor.getValue();
    }
}
