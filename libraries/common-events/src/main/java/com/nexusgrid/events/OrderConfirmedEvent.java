package com.nexusgrid.events;

import java.time.Instant;
import java.util.UUID;

/**
 * Published by order-service when payment is approved and the order is confirmed.
 */
public record OrderConfirmedEvent(
    UUID eventId,
    UUID orderId,
    String customerId,
    Instant occurredAt
) implements DomainEvent {

    @Override
    public String eventType() {
        return "ORDER_CONFIRMED";
    }

    @Override
    public String aggregateId() {
        return orderId.toString();
    }
}
