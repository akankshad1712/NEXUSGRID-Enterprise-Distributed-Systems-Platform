package com.nexusgrid.order.application;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.nexusgrid.events.Topics;
import com.nexusgrid.order.api.CreateOrderRequest;
import com.nexusgrid.order.domain.OrderEntity;
import com.nexusgrid.order.domain.OrderStatus;
import com.nexusgrid.order.domain.OutboxEvent;
import com.nexusgrid.order.infrastructure.OrderRepository;
import com.nexusgrid.order.infrastructure.OutboxEventRepository;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock OrderRepository        orderRepo;
    @Mock OutboxEventRepository  outboxRepo;

    OrderService service;

    @BeforeEach
    void setUp() {
        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        service = new OrderService(orderRepo, outboxRepo, mapper, new SimpleMeterRegistry());

        lenient().when(orderRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        lenient().when(outboxRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    private CreateOrderRequest req() {
        return new CreateOrderRequest("customer-1", "SKU-001", 2, new BigDecimal("49.99"));
    }

    private OrderEntity persistedOrder() {
        var order = new OrderEntity(UUID.randomUUID(), "customer-1", "SKU-001", 2,
                                    new BigDecimal("49.99"), "key-1");
        order.startInventoryConfirmation();
        return order;
    }

    private OrderEntity paymentStageOrder() {
        var order = persistedOrder();
        order.startPaymentConfirmation();
        return order;
    }

    // ── createOrder ────────────────────────────────────────────────────────

    @Test
    void createOrder_persistsOrderAndOutboxInSameCall() {
        String key = UUID.randomUUID().toString();
        when(orderRepo.findByIdempotencyKey(key)).thenReturn(Optional.empty());

        var response = service.createOrder(key, req());

        ArgumentCaptor<OrderEntity> orderCaptor = ArgumentCaptor.forClass(OrderEntity.class);
        verify(orderRepo).save(orderCaptor.capture());
        OrderEntity saved = orderCaptor.getValue();
        assertThat(saved.getStatus()).isEqualTo(OrderStatus.CONFIRMING_INVENTORY);
        assertThat(saved.getIdempotencyKey()).isEqualTo(key);

        ArgumentCaptor<OutboxEvent> outboxCaptor = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(outboxRepo).save(outboxCaptor.capture());
        assertThat(outboxCaptor.getValue().getTopic()).isEqualTo(Topics.ORDER_CREATED);
        assertThat(outboxCaptor.getValue().getAggregateId()).isEqualTo(saved.getId().toString());

        assertThat(response.replayed()).isFalse();
    }

    @Test
    void createOrder_idempotent_returnsCachedOrder_withoutNewOutbox() {
        String key = UUID.randomUUID().toString();
        var existing = new OrderEntity(UUID.randomUUID(), "c1", "SKU-002", 1,
                                       new BigDecimal("9.99"), key);
        when(orderRepo.findByIdempotencyKey(key)).thenReturn(Optional.of(existing));

        var response = service.createOrder(key, new CreateOrderRequest("c1", "SKU-002", 1, new BigDecimal("9.99")));

        assertThat(response.replayed()).isTrue();
        verify(orderRepo, never()).save(any());
        verify(outboxRepo, never()).save(any());
    }

    // ── Saga continuation events ──────────────────────────────────────────

    @Test
    void onInventoryReserved_transitionsAndQueuesPaymentRequest() {
        UUID id = UUID.randomUUID();
        var order = persistedOrder();
        when(orderRepo.findById(id)).thenReturn(Optional.of(order));

        service.onInventoryReserved(id);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.CONFIRMING_PAYMENT);
        ArgumentCaptor<OutboxEvent> captor = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(outboxRepo).save(captor.capture());
        assertThat(captor.getValue().getTopic()).isEqualTo(Topics.PAYMENT_REQUEST);
    }

    @Test
    void onPaymentApproved_confirmsAndQueuesOrderConfirmed() {
        UUID id = UUID.randomUUID();
        var order = paymentStageOrder();
        when(orderRepo.findById(id)).thenReturn(Optional.of(order));

        service.onPaymentApproved(id);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
        ArgumentCaptor<OutboxEvent> captor = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(outboxRepo).save(captor.capture());
        assertThat(captor.getValue().getTopic()).isEqualTo(Topics.ORDER_CONFIRMED);
    }

    @Test
    void onInventoryFailed_cancelsAndQueuesOrderCancelled() {
        UUID id = UUID.randomUUID();
        var order = persistedOrder();
        when(orderRepo.findById(id)).thenReturn(Optional.of(order));

        service.onInventoryFailed(id, "Insufficient stock");

        assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(order.getCancellationReason()).contains("Insufficient stock");
        ArgumentCaptor<OutboxEvent> captor = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(outboxRepo).save(captor.capture());
        assertThat(captor.getValue().getTopic()).isEqualTo(Topics.ORDER_CANCELLED);
    }

    @Test
    void onPaymentDeclined_cancelsAndQueuesOrderCancelled() {
        UUID id = UUID.randomUUID();
        var order = paymentStageOrder();
        when(orderRepo.findById(id)).thenReturn(Optional.of(order));

        service.onPaymentDeclined(id, "Card declined");

        assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        ArgumentCaptor<OutboxEvent> captor = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(outboxRepo).save(captor.capture());
        assertThat(captor.getValue().getTopic()).isEqualTo(Topics.ORDER_CANCELLED);
    }
}
