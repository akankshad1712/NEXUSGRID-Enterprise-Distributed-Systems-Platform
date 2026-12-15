package com.nexusgrid.order.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * JPA entity representing a customer order.
 *
 * The idempotency_key column has a unique constraint so that duplicate
 * HTTP submissions from clients are detected at the database level.
 */
@Entity
@Table(
    name = "orders",
    uniqueConstraints = @UniqueConstraint(name = "uq_orders_idempotency_key", columnNames = "idempotency_key")
)
public class OrderEntity {

    @Id
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(name = "customer_id", nullable = false, length = 120)
    private String customerId;

    @Column(nullable = false, length = 120)
    private String sku;

    @Column(nullable = false)
    private int quantity;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private OrderStatus status;

    @Column(name = "idempotency_key", nullable = false, length = 128)
    private String idempotencyKey;

    @Column(name = "cancellation_reason", length = 256)
    private String cancellationReason;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(nullable = false)
    private long version;

    protected OrderEntity() {}

    public OrderEntity(UUID id, String customerId, String sku, int quantity,
                       BigDecimal amount, String idempotencyKey) {
        this.id             = id;
        this.customerId     = customerId;
        this.sku            = sku;
        this.quantity       = quantity;
        this.amount         = amount;
        this.idempotencyKey = idempotencyKey;
        this.status         = OrderStatus.PENDING;
        Instant now = Instant.now();
        this.createdAt      = now;
        this.updatedAt      = now;
    }

    // ── State transitions ──────────────────────────────────────────────────

    public void startInventoryConfirmation() {
        requireStatus(OrderStatus.PENDING);
        this.status    = OrderStatus.CONFIRMING_INVENTORY;
        this.updatedAt = Instant.now();
    }

    public void startPaymentConfirmation() {
        requireStatus(OrderStatus.CONFIRMING_INVENTORY);
        this.status    = OrderStatus.CONFIRMING_PAYMENT;
        this.updatedAt = Instant.now();
    }

    public void confirm() {
        requireStatus(OrderStatus.CONFIRMING_PAYMENT);
        this.status    = OrderStatus.CONFIRMED;
        this.updatedAt = Instant.now();
    }

    public void cancel(String reason) {
        if (this.status == OrderStatus.CONFIRMED) {
            throw new IllegalStateException("Cannot cancel an already confirmed order");
        }
        this.status             = OrderStatus.CANCELLED;
        this.cancellationReason = reason;
        this.updatedAt          = Instant.now();
    }

    private void requireStatus(OrderStatus required) {
        if (this.status != required) {
            throw new IllegalStateException(
                "Expected status %s but was %s".formatted(required, this.status));
        }
    }

    // ── Accessors ──────────────────────────────────────────────────────────

    public UUID getId()                  { return id; }
    public String getCustomerId()        { return customerId; }
    public String getSku()               { return sku; }
    public int getQuantity()             { return quantity; }
    public BigDecimal getAmount()        { return amount; }
    public OrderStatus getStatus()       { return status; }
    public String getIdempotencyKey()    { return idempotencyKey; }
    public String getCancellationReason(){ return cancellationReason; }
    public Instant getCreatedAt()        { return createdAt; }
    public Instant getUpdatedAt()        { return updatedAt; }
    public long getVersion()             { return version; }
}
