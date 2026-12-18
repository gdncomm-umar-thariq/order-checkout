package com.example.order_checkout.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.Generated;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * One order = one product (quantity 1 to 10). Table: orders (V2).
 * Buyer, address, product and prices are copied in at order time.
 */
@Entity
@Table(name = "orders") // "order" is a reserved word in SQL
@Getter
@Setter
@NoArgsConstructor
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Made by the database (e.g. ORD-20261218-00000001); read back after insert. */
    @Generated
    @Column(name = "order_number", insertable = false, updatable = false)
    private String orderNumber;

    @Column(name = "idempotency_key", nullable = false, updatable = false)
    private String idempotencyKey;

    /** Null for a guest order. */
    @Column(name = "user_id")
    private String userId;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "status", nullable = false)
    @Setter(lombok.AccessLevel.NONE) // change it only through changeStatus()
    private OrderStatus status = OrderStatus.PENDING;

    // ---- Buyer ----
    @Column(name = "customer_email", nullable = false)
    private String customerEmail;

    @Column(name = "customer_name", nullable = false)
    private String customerName;

    @Column(name = "customer_phone", nullable = false)
    private String customerPhone;

    // ---- Shipping address ----
    @Column(name = "ship_address_line1", nullable = false)
    private String shipAddressLine1;

    @Column(name = "ship_address_line2")
    private String shipAddressLine2;

    @Column(name = "ship_city", nullable = false)
    private String shipCity;

    @Column(name = "ship_state", nullable = false)
    private String shipState;

    @Column(name = "ship_pincode", nullable = false)
    private String shipPincode;

    // ---- Product ----
    @Column(name = "product_id", nullable = false)
    private String productId;

    @Column(name = "merchant_id", nullable = false)
    private String merchantId;

    @Column(name = "product_name", nullable = false)
    private String productName;

    @Column(name = "variant")
    private String variant;

    @Column(name = "product_image_url")
    private String productImageUrl;

    @Column(name = "merchant_name", nullable = false)
    private String merchantName;

    @Column(name = "unit_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal unitPrice;

    @Column(name = "quantity", nullable = false)
    private Integer quantity;

    // ---- Price breakdown ----
    @Column(name = "subtotal_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal subtotalAmount;

    @Column(name = "shipping_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal shippingAmount = BigDecimal.ZERO;

    @Column(name = "handling_fee_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal handlingFeeAmount = BigDecimal.ZERO;

    @Column(name = "discount_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal discountAmount = BigDecimal.ZERO;

    @Column(name = "total_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalAmount;

    // ---- Bookkeeping ----
    @Version
    @Column(name = "version", nullable = false)
    private Integer version;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    /** Moves the order to a new status, or throws if that move is not allowed. */
    public void changeStatus(OrderStatus next) {
        if (!status.canMoveTo(next)) {
            throw new IllegalStateException(
                    "Order " + orderNumber + " cannot move from " + status + " to " + next);
        }
        this.status = next;
    }
}
