package com.nexusgrid.events;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Published by order-service when a new order is successfully persisted.
 * Triggers inventory reservation in the Saga.
 */
public record OrderCreatedEvent(
    UUID eventId,
    UUID orderId,
    String customerId,
    String sku,
    int quantity,
    BigDecimal amount,
    Instant occurredAt
) implements DomainEvent {

    @Override
    public String eventType() {
        return "ORDER_CREATED";
    }

    @Override
    public String aggregateId() {
        return orderId.toString();
    }
}
