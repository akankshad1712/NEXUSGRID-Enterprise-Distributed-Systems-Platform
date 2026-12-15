package com.nexusgrid.events;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Published by payment-service when a payment is processed (approved or declined).
 */
public record PaymentProcessedEvent(
    UUID eventId,
    UUID orderId,
    UUID paymentId,
    BigDecimal amount,
    String status,          // APPROVED | DECLINED
    String failureReason,   // null when approved
    Instant occurredAt
) implements DomainEvent {

    @Override
    public String eventType() {
        return "PAYMENT_PROCESSED";
    }

    @Override
    public String aggregateId() {
        return orderId.toString();
    }
}
