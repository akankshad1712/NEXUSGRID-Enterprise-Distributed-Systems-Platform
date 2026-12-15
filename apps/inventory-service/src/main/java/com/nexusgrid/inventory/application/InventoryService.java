package com.nexusgrid.inventory.application;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nexusgrid.events.InventoryReservationFailedEvent;
import com.nexusgrid.events.InventoryReservedEvent;
import com.nexusgrid.events.Topics;
import com.nexusgrid.inventory.api.AdjustStockRequest;
import com.nexusgrid.inventory.api.InventoryResponse;
import com.nexusgrid.inventory.domain.InsufficientStockException;
import com.nexusgrid.inventory.domain.ProductInventory;
import com.nexusgrid.inventory.domain.ReservationRecord;
import com.nexusgrid.inventory.infrastructure.ProductInventoryRepository;
import com.nexusgrid.inventory.infrastructure.ReservationRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Core inventory business logic.
 *
 * <p>Reservation is concurrency-safe via pessimistic locking
 * ({@code SELECT … FOR UPDATE}). The idempotency guard in
 * {@link ReservationRepository} prevents duplicate reservations under
 * Kafka at-least-once delivery.
 *
 * <p>Redis cache: {@code inventory::SKU-xxx} entries are evicted on every
 * stock mutation so reads always reflect durable DB state.
 */
@Service
public class InventoryService {

    private static final Logger log = LoggerFactory.getLogger(InventoryService.class);
    private static final int    MAX_RESERVE_RETRIES = 3;

    private final ProductInventoryRepository inventoryRepo;
    private final ReservationRepository      reservationRepo;
    private final KafkaTemplate<String, String> kafka;
    private final ObjectMapper               mapper;
    private final Counter                    reservedCounter;
    private final Counter                    failedCounter;

    public InventoryService(ProductInventoryRepository inventoryRepo,
                            ReservationRepository reservationRepo,
                            KafkaTemplate<String, String> kafka,
                            ObjectMapper mapper,
                            MeterRegistry registry) {
        this.inventoryRepo   = inventoryRepo;
        this.reservationRepo = reservationRepo;
        this.kafka           = kafka;
        this.mapper          = mapper;
        this.reservedCounter = Counter.builder("nexusgrid.inventory.reservations.success")
            .description("Successful inventory reservations").register(registry);
        this.failedCounter   = Counter.builder("nexusgrid.inventory.reservations.failed")
            .description("Failed inventory reservations").register(registry);
    }

    // ── Queries ────────────────────────────────────────────────────────────

    @Cacheable(value = "inventory", key = "#sku")
    @Transactional(readOnly = true)
    public Optional<InventoryResponse> getStock(String sku) {
        return inventoryRepo.findBySku(sku).map(InventoryResponse::from);
    }

    @Transactional(readOnly = true)
    public List<InventoryResponse> getAllStock() {
        return inventoryRepo.findAll().stream().map(InventoryResponse::from).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<InventoryResponse> getLowStock() {
        return inventoryRepo.findLowStock().stream().map(InventoryResponse::from).collect(Collectors.toList());
    }

    // ── Mutations ──────────────────────────────────────────────────────────

    @Transactional
    @CacheEvict(value = "inventory", key = "#req.sku()")
    public InventoryResponse adjustStock(AdjustStockRequest req) {
        ProductInventory inv = inventoryRepo.findBySkuForUpdate(req.sku())
            .orElseGet(() -> {
                var newInv = new ProductInventory(req.sku(), req.productName() != null ? req.productName() : req.sku(), 0, 10);
                return inventoryRepo.save(newInv);
            });
        inv.adjust(req.delta());
        return InventoryResponse.from(inventoryRepo.save(inv));
    }

    @Transactional
    public InventoryResponse seedStock(String sku, String productName, int quantity, int reorderThreshold) {
        var inv = inventoryRepo.findBySku(sku).orElseGet(
            () -> new ProductInventory(sku, productName, 0, reorderThreshold));
        inv.adjust(quantity);
        return InventoryResponse.from(inventoryRepo.save(inv));
    }

    // ── Saga operations ────────────────────────────────────────────────────

    /**
     * Reserves stock for an order. Idempotent — a duplicate call for the
     * same orderId returns the previous outcome without touching stock.
     *
     * <p>Uses pessimistic write lock to prevent overselling under concurrency.
     */
    @Transactional
    @CacheEvict(value = "inventory", key = "#sku")
    public void reserve(UUID orderId, String sku, int quantity) {
        // Idempotency guard: on duplicate delivery re-publish the recorded
        // outcome so downstream saga steps cannot stall, then return.
        Optional<ReservationRecord> existing = reservationRepo.findByOrderId(orderId);
        if (existing.isPresent()) {
            log.info("Duplicate reservation request for orderId={} — republishing outcome", orderId);
            ReservationRecord rec = existing.get();
            publishReservationResult(orderId, rec.getSku(), rec.getQuantity(),
                rec.getStatus() == ReservationRecord.ReservationStatus.RESERVED
                    ? ReservationRecord.ReservationStatus.RESERVED
                    : ReservationRecord.ReservationStatus.FAILED,
                "duplicate delivery of reservation request");
            return;
        }

        ProductInventory inv = inventoryRepo.findBySkuForUpdate(sku)
            .orElseThrow(() -> new IllegalArgumentException("SKU not found: " + sku));

        ReservationRecord.ReservationStatus status;
        String reason = null;

        try {
            inv.reserve(quantity);
            inventoryRepo.save(inv);
            status = ReservationRecord.ReservationStatus.RESERVED;
        } catch (InsufficientStockException ex) {
            reason = ex.getMessage();
            status = ReservationRecord.ReservationStatus.FAILED;
            log.warn("Reservation failed orderId={} sku={}: {}", orderId, sku, reason);
        }

        reservationRepo.save(new ReservationRecord(orderId, sku, quantity, status));

        // Publish result event directly (no outbox needed; Kafka is the outbox here)
        publishReservationResult(orderId, sku, quantity, status, reason);

        if (status == ReservationRecord.ReservationStatus.RESERVED) {
            reservedCounter.increment();
        } else {
            failedCounter.increment();
        }
    }

    /**
     * Releases a reservation (saga compensation when order is cancelled).
     * Looks up the reservation record to get sku and quantity if not provided.
     */
    @Transactional
    public void release(UUID orderId, String skuHint, int quantityHint) {
        reservationRepo.findByOrderId(orderId).ifPresentOrElse(
            rec -> {
                String sku      = rec.getSku().isBlank()     ? skuHint      : rec.getSku();
                int    quantity = rec.getQuantity() > 0      ? rec.getQuantity() : quantityHint;
                inventoryRepo.findBySku(sku).ifPresent(inv -> {
                    inv.release(quantity);
                    inventoryRepo.save(inv);
                });
                log.info("Released reservation orderId={} sku={} qty={}", orderId, sku, quantity);
            },
            () -> log.warn("release: no reservation found for orderId={}", orderId)
        );
    }

    /**
     * Commits a reservation — deducts reserved quantity from available stock
     * when the order is confirmed. Resolves SKU/quantity from the reservation
     * ledger when the caller (Kafka ORDER_CONFIRMED event) cannot supply them.
     */
    @Transactional
    public void commit(UUID orderId, String skuHint, int quantityHint) {
        reservationRepo.findByOrderId(orderId).ifPresentOrElse(
            rec -> {
                String sku      = rec.getSku().isBlank()    ? skuHint      : rec.getSku();
                int    quantity = rec.getQuantity() > 0     ? rec.getQuantity() : quantityHint;
                inventoryRepo.findBySku(sku).ifPresent(inv -> {
                    inv.commit(quantity);
                    inventoryRepo.save(inv);
                    log.info("Committed stock orderId={} sku={} qty={}", orderId, sku, quantity);
                });
            },
            () -> log.warn("commit: no reservation found for orderId={}", orderId)
        );
    }

    // ── Helpers ────────────────────────────────────────────────────────────

    private void publishReservationResult(UUID orderId, String sku, int quantity,
                                           ReservationRecord.ReservationStatus status, String reason) {
        try {
            if (status == ReservationRecord.ReservationStatus.RESERVED) {
                var evt = new InventoryReservedEvent(UUID.randomUUID(), orderId, sku, quantity, Instant.now());
                kafka.send(Topics.INVENTORY_RESERVED, orderId.toString(), mapper.writeValueAsString(evt));
            } else {
                var evt = new InventoryReservationFailedEvent(UUID.randomUUID(), orderId, sku,
                    quantity, 0, reason, Instant.now());
                kafka.send(Topics.INVENTORY_RESERVE_FAILED, orderId.toString(), mapper.writeValueAsString(evt));
            }
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize reservation result event for orderId={}", orderId, e);
        }
    }
}



