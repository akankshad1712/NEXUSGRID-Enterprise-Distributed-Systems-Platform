package com.nexusgrid.events;

import java.time.Instant;
import java.util.UUID;

/**
 * Published by inventory-service when stock is successfully reserved for an order.
 */
public record InventoryReservedEvent(
    UUID eventId,
    UUID orderId,
    String sku,
    int reservedQuantity,
    Instant occurredAt
) implements DomainEvent {

    @Override
    public String eventType() {
        return "INVENTORY_RESERVED";
    }

    @Override
    public String aggregateId() {
        return orderId.toString();
    }
}
