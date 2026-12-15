package com.nexusgrid.events;

import java.time.Instant;
import java.util.UUID;

/**
 * Published by inventory-service when stock reservation fails (insufficient stock).
 * Triggers order cancellation in the Saga.
 */
public record InventoryReservationFailedEvent(
    UUID eventId,
    UUID orderId,
    String sku,
    int requestedQuantity,
    int availableQuantity,
    String reason,
    Instant occurredAt
) implements DomainEvent {

    @Override
    public String eventType() {
        return "INVENTORY_RESERVATION_FAILED";
    }

    @Override
    public String aggregateId() {
        return orderId.toString();
    }
}
