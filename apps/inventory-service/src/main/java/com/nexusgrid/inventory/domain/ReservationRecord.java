package com.nexusgrid.inventory.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/**
 * Idempotency guard for inventory reservations.
 *
 * <p>When a RESERVE event arrives for an orderId that already has a
 * ReservationRecord, the consumer returns the previous outcome without
 * modifying stock. This makes inventory consumers idempotent under
 * Kafka at-least-once delivery.
 */
@Entity
@Table(
    name = "inventory_reservations",
    indexes = { @Index(name = "idx_res_order_id", columnList = "order_id", unique = true) }
)
public class ReservationRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_id", nullable = false, unique = true)
    private UUID orderId;

    @Column(nullable = false, length = 120)
    private String sku;

    @Column(nullable = false)
    private int quantity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private ReservationStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ReservationRecord() {}

    public ReservationRecord(UUID orderId, String sku, int quantity, ReservationStatus status) {
        this.orderId   = orderId;
        this.sku       = sku;
        this.quantity  = quantity;
        this.status    = status;
        this.createdAt = Instant.now();
    }

    public enum ReservationStatus { RESERVED, FAILED, RELEASED }

    public Long              getId()       { return id; }
    public UUID              getOrderId()  { return orderId; }
    public String            getSku()      { return sku; }
    public int               getQuantity() { return quantity; }
    public ReservationStatus getStatus()   { return status; }
    public Instant           getCreatedAt(){ return createdAt; }
}
