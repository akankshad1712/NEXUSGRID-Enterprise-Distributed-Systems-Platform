package com.nexusgrid.order.application;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nexusgrid.events.OrderCancelledEvent;
import com.nexusgrid.events.OrderConfirmedEvent;
import com.nexusgrid.events.OrderCreatedEvent;
import com.nexusgrid.events.PaymentRequestedEvent;
import com.nexusgrid.events.Topics;
import com.nexusgrid.order.api.CreateOrderRequest;
import com.nexusgrid.order.api.OrderResponse;
import com.nexusgrid.order.domain.OrderEntity;
import com.nexusgrid.order.domain.OrderStatus;
import com.nexusgrid.order.domain.OutboxEvent;
import com.nexusgrid.order.infrastructure.OrderRepository;
import com.nexusgrid.order.infrastructure.OutboxEventRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * Application service for the order domain.
 *
 * <p>All writes are transactional. The outbox pattern guarantees event delivery:
 * the OutboxEvent is written inside the same DB transaction as the order row.
 * The {@link OutboxPublisher} picks it up asynchronously.
 */
@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private final OrderRepository      orderRepo;
    private final OutboxEventRepository outboxRepo;
    private final ObjectMapper          mapper;
    private final Counter               ordersCreatedCounter;
    private final Counter               ordersCancelledCounter;

    public OrderService(OrderRepository orderRepo,
                        OutboxEventRepository outboxRepo,
                        ObjectMapper mapper,
                        MeterRegistry registry) {
        this.orderRepo   = orderRepo;
        this.outboxRepo  = outboxRepo;
        this.mapper      = mapper;
        this.ordersCreatedCounter   = Counter.builder("nexusgrid.orders.created")
            .description("Total orders created").register(registry);
        this.ordersCancelledCounter = Counter.builder("nexusgrid.orders.cancelled")
            .description("Total orders cancelled").register(registry);
    }

    /**
     * Creates a new order and queues an OrderCreatedEvent in the outbox.
     * Idempotent: returns the existing order if the key already exists.
     *
     * @return OrderResponse with replayed=true when the key already existed
     */
    @Transactional
    public OrderResponse createOrder(String idempotencyKey, CreateOrderRequest req) {
        Optional<OrderEntity> existing = orderRepo.findByIdempotencyKey(idempotencyKey);
        if (existing.isPresent()) {
            log.info("Replayed order for idempotency-key={}", idempotencyKey);
            return OrderResponse.from(existing.get(), true);
        }

        UUID orderId = UUID.randomUUID();
        var order = new OrderEntity(orderId, req.customerId(), req.sku(),
                                    req.quantity(), req.amount(), idempotencyKey);
        order.startInventoryConfirmation();
        orderRepo.save(order);

        // Write outbox event in the same transaction
        queueOutboxEvent(order);

        ordersCreatedCounter.increment();
        log.info("Order created orderId={} customerId={} sku={} qty={}",
                 orderId, req.customerId(), req.sku(), req.quantity());

        return OrderResponse.from(order, false);
    }

    @Transactional(readOnly = true)
    public Page<OrderResponse> listOrders(Pageable pageable) {
        return orderRepo.findAll(pageable).map(o -> OrderResponse.from(o, false));
    }

    @Transactional(readOnly = true)
    public Optional<OrderResponse> getOrder(UUID id) {
        return orderRepo.findById(id).map(o -> OrderResponse.from(o, false));
    }

    @Transactional(readOnly = true)
    public Page<OrderResponse> listByCustomer(String customerId, Pageable pageable) {
        return orderRepo.findByCustomerId(customerId, pageable)
                        .map(o -> OrderResponse.from(o, false));
    }

    // ── Saga callbacks (invoked by Kafka consumers) ────────────────────────

    @Transactional
    public void onInventoryReserved(UUID orderId) {
        orderRepo.findById(orderId).ifPresentOrElse(order -> {
            order.startPaymentConfirmation();
            orderRepo.save(order);
            // Request payment authorization via the outbox (saga continuation).
            queueOutbox(order, Topics.PAYMENT_REQUEST,
                new PaymentRequestedEvent(UUID.randomUUID(), order.getId(),
                    order.getCustomerId(), order.getAmount(), Instant.now()));
            log.info("Order {} inventory reserved → payment requested", orderId);
        }, () -> log.warn("onInventoryReserved: order {} not found", orderId));
    }

    @Transactional
    public void onInventoryFailed(UUID orderId, String reason) {
        orderRepo.findById(orderId).ifPresentOrElse(order -> {
            order.cancel("Inventory reservation failed: " + reason);
            orderRepo.save(order);
            // Cancellation event drives inventory compensation + notification.
            queueOutbox(order, Topics.ORDER_CANCELLED,
                new OrderCancelledEvent(UUID.randomUUID(), order.getId(),
                    order.getCustomerId(), order.getCancellationReason(), Instant.now()));
            ordersCancelledCounter.increment();
            log.warn("Order {} cancelled: inventory failed – {}", orderId, reason);
        }, () -> log.warn("onInventoryFailed: order {} not found", orderId));
    }

    @Transactional
    public void onPaymentApproved(UUID orderId) {
        orderRepo.findById(orderId).ifPresentOrElse(order -> {
            order.confirm();
            orderRepo.save(order);
            queueOutbox(order, Topics.ORDER_CONFIRMED,
                new OrderConfirmedEvent(UUID.randomUUID(), order.getId(),
                    order.getCustomerId(), Instant.now()));
            log.info("Order {} CONFIRMED", orderId);
        }, () -> log.warn("onPaymentApproved: order {} not found", orderId));
    }

    @Transactional
    public void onPaymentDeclined(UUID orderId, String reason) {
        orderRepo.findById(orderId).ifPresentOrElse(order -> {
            order.cancel("Payment declined: " + reason);
            orderRepo.save(order);
            queueOutbox(order, Topics.ORDER_CANCELLED,
                new OrderCancelledEvent(UUID.randomUUID(), order.getId(),
                    order.getCustomerId(), order.getCancellationReason(), Instant.now()));
            ordersCancelledCounter.increment();
            log.warn("Order {} cancelled: payment declined – {}", orderId, reason);
        }, () -> log.warn("onPaymentDeclined: order {} not found", orderId));
    }

    // ── Stats ──────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public OrderStats getStats() {
        return new OrderStats(
            orderRepo.countByStatus(OrderStatus.PENDING),
            orderRepo.countByStatus(OrderStatus.CONFIRMING_INVENTORY),
            orderRepo.countByStatus(OrderStatus.CONFIRMING_PAYMENT),
            orderRepo.countByStatus(OrderStatus.CONFIRMED),
            orderRepo.countByStatus(OrderStatus.CANCELLED),
            outboxRepo.countByPublishedFalse()
        );
    }

    // ── Helpers ────────────────────────────────────────────────────────────

    private void queueOutboxEvent(OrderEntity order) {
        queueOutbox(order, Topics.ORDER_CREATED,
            new OrderCreatedEvent(
                UUID.randomUUID(), order.getId(), order.getCustomerId(),
                order.getSku(), order.getQuantity(), order.getAmount(), Instant.now()));
    }

    private void queueOutbox(OrderEntity order, String topic, Object event) {
        try {
            String json = mapper.writeValueAsString(event);
            var outbox  = new OutboxEvent(UUID.randomUUID(), topic,
                                          order.getId().toString(),
                                          event.getClass().getName(), json);
            outboxRepo.save(outbox);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to serialize outbox event", e);
        }
    }

    public record OrderStats(long pending, long confirmingInventory,
                              long confirmingPayment, long confirmed,
                              long cancelled, long pendingOutbox) {}
}
