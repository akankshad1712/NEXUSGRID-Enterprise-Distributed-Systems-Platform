package com.nexusgrid.events;

import java.time.Instant;
import java.util.UUID;

/**
 * Published by order-service when an order is cancelled (payment declined or inventory failed).
 * Triggers inventory compensation in the Saga.
 */
public record OrderCancelledEvent(
    UUID eventId,
    UUID orderId,
    String customerId,
    String reason,
    Instant occurredAt
) implements DomainEvent {

    @Override
    public String eventType() {
        return "ORDER_CANCELLED";
    }

    @Override
    public String aggregateId() {
        return orderId.toString();
    }
}
