package com.nexusgrid.inventory.domain;

import jakarta.persistence.*;
import java.time.Instant;

/**
 * Durable inventory record per SKU.
 *
 * <p>Concurrency safety: the {@code @Version} column enables optimistic
 * locking. A concurrent reservation that hits a stale version will throw
 * {@link jakarta.persistence.OptimisticLockException}, which the service
 * retries up to 3 times before returning insufficient-stock.
 *
 * <p>The {@code reserved} quantity tracks stock committed to in-flight orders
 * (Saga stage: CONFIRMING_PAYMENT). When an order is confirmed the reserved
 * quantity is decremented from both {@code available} and {@code reserved}.
 * When an order is cancelled the reserved quantity is released back.
 */
@Entity
@Table(
    name = "product_inventory",
    indexes = { @Index(name = "idx_inv_sku", columnList = "sku", unique = true) }
)
public class ProductInventory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 120)
    private String sku;

    @Column(name = "product_name", nullable = false, length = 255)
    private String productName;

    /** Total physical stock on hand. */
    @Column(nullable = false)
    private int available;

    /** Stock committed to in-flight orders (not yet confirmed). */
    @Column(nullable = false)
    private int reserved;

    @Column(name = "reorder_threshold", nullable = false)
    private int reorderThreshold;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(nullable = false)
    private long version;

    protected ProductInventory() {}

    public ProductInventory(String sku, String productName, int available, int reorderThreshold) {
        this.sku               = sku;
        this.productName       = productName;
        this.available         = available;
        this.reserved          = 0;
        this.reorderThreshold  = reorderThreshold;
        Instant now = Instant.now();
        this.createdAt         = now;
        this.updatedAt         = now;
    }

    // ── Domain operations ──────────────────────────────────────────────────

    /**
     * Atomically reserves {@code qty} units.
     *
     * @throws InsufficientStockException if net-available < qty
     */
    public void reserve(int qty) {
        int netAvailable = this.available - this.reserved;
        if (netAvailable < qty) {
            throw new InsufficientStockException(sku, qty, netAvailable);
        }
        this.reserved += qty;
        this.updatedAt = Instant.now();
    }

    /**
     * Releases a previously reserved quantity (saga compensation).
     */
    public void release(int qty) {
        this.reserved = Math.max(0, this.reserved - qty);
        this.updatedAt = Instant.now();
    }

    /**
     * Commits a reservation — deducts from available stock.
     * Called when payment is confirmed.
     */
    public void commit(int qty) {
        this.available = Math.max(0, this.available - qty);
        this.reserved  = Math.max(0, this.reserved  - qty);
        this.updatedAt = Instant.now();
    }

    /**
     * Adjusts stock levels directly (admin use).
     */
    public void adjust(int delta) {
        int next = this.available + delta;
        if (next < 0) throw new IllegalArgumentException("Stock cannot be negative");
        this.available = next;
        this.updatedAt = Instant.now();
    }

    public int netAvailable() { return available - reserved; }
    public boolean isBelowReorderThreshold() { return netAvailable() <= reorderThreshold; }

    // ── Accessors ──────────────────────────────────────────────────────────

    public Long    getId()               { return id; }
    public String  getSku()              { return sku; }
    public String  getProductName()      { return productName; }
    public int     getAvailable()        { return available; }
    public int     getReserved()         { return reserved; }
    public int     getReorderThreshold() { return reorderThreshold; }
    public Instant getCreatedAt()        { return createdAt; }
    public Instant getUpdatedAt()        { return updatedAt; }
    public long    getVersion()          { return version; }
}
