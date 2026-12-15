package com.nexusgrid.payment.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Durable payment record.
 *
 * <p>The idempotency_key (orderId + ":" + attempt) prevents duplicate charges
 * when Kafka redelivers the payment-request event.
 *
 * <p>SIMULATED approval logic: orders with amount > 999.99 or ending in .00
 * are declined to demonstrate the failure path in the Saga.
 */
@Entity
@Table(
    name = "payment_records",
    uniqueConstraints = @UniqueConstraint(name = "uq_payment_order_id", columnNames = "order_id")
)
public class PaymentRecord {

    @Id
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(name = "order_id", nullable = false)
    private UUID orderId;

    @Column(name = "customer_id", nullable = false, length = 120)
    private String customerId;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private PaymentStatus status;

    @Column(name = "failure_reason", length = 256)
    private String failureReason;

    @Column(name = "idempotency_key", nullable = false, length = 256)
    private String idempotencyKey;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected PaymentRecord() {}

    private PaymentRecord(UUID id, UUID orderId, String customerId, BigDecimal amount,
                           PaymentStatus status, String failureReason, String idempotencyKey) {
        this.id             = id;
        this.orderId        = orderId;
        this.customerId     = customerId;
        this.amount         = amount;
        this.status         = status;
        this.failureReason  = failureReason;
        this.idempotencyKey = idempotencyKey;
        this.createdAt      = Instant.now();
    }

    /**
     * Simulates payment authorization.
     * Decline conditions (for demo/testing):
     * - Amount > 999.99 (over limit)
     * - Amount ends in .00 (simulate a "blocked card" scenario for testing)
     */
    public static PaymentRecord simulate(UUID orderId, String customerId, BigDecimal amount, String idempotencyKey) {
        boolean approved;
        String reason = null;

        if (amount.compareTo(new BigDecimal("999.99")) > 0) {
            approved = false;
            reason   = "Amount exceeds single-transaction limit";
        } else if (amount.scale() >= 2 && amount.remainder(BigDecimal.ONE).compareTo(BigDecimal.ZERO) == 0) {
            approved = false;
            reason   = "Card declined by issuer (simulated)";
        } else {
            approved = true;
        }

        return new PaymentRecord(
            UUID.randomUUID(), orderId, customerId, amount,
            approved ? PaymentStatus.APPROVED : PaymentStatus.DECLINED,
            reason, idempotencyKey
        );
    }

    public UUID          getId()            { return id; }
    public UUID          getOrderId()       { return orderId; }
    public String        getCustomerId()    { return customerId; }
    public BigDecimal    getAmount()        { return amount; }
    public PaymentStatus getStatus()        { return status; }
    public String        getFailureReason() { return failureReason; }
    public String        getIdempotencyKey(){ return idempotencyKey; }
    public Instant       getCreatedAt()     { return createdAt; }
    public boolean       isApproved()       { return status == PaymentStatus.APPROVED; }
}
