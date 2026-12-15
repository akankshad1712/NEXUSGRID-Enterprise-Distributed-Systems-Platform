package com.nexusgrid.events;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Published by order-service (transactional outbox) once inventory is
 * reserved for an order, requesting payment authorization.
 */
public record PaymentRequestedEvent(
    UUID       eventId,
    UUID       orderId,
    String     customerId,
    BigDecimal amount,
    Instant    occurredAt
) implements DomainEvent {

    @Override
    public String eventType() {
        return "PAYMENT_REQUESTED";
    }

    @Override
    public String aggregateId() {
        return orderId.toString();
    }
}
