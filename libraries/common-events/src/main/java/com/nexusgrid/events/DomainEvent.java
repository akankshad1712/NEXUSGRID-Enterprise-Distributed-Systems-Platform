package com.nexusgrid.events;

import java.time.Instant;
import java.util.UUID;

/**
 * Marker interface for all domain events published over Kafka.
 */
public interface DomainEvent {
    UUID eventId();
    String eventType();
    String aggregateId();
    Instant occurredAt();
}
