package com.nexusgrid.order.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/**
 * Transactional Outbox record for the order-service.
 *
 * Written in the same DB transaction as the business operation.
 * A background publisher reads unpublished rows and sends them to Kafka,
 * then marks them published. This guarantees at-least-once delivery even
 * if the application crashes between the DB commit and the Kafka send.
 */
@Entity
@Table(
    name = "outbox_events",
    indexes = {
        @Index(name = "idx_outbox_published_created", columnList = "published, created_at")
    }
)
public class OutboxEvent {

    @Id
    @Column(updatable = false, nullable = false)
    private UUID id;

    /** Kafka topic to publish this event on. */
    @Column(name = "topic", nullable = false, length = 128)
    private String topic;

    /** Kafka message key (usually the aggregate ID for partition locality). */
    @Column(name = "aggregate_id", nullable = false, length = 128)
    private String aggregateId;

    /** Fully-qualified Java event type name. */
    @Column(name = "event_type", nullable = false, length = 128)
    private String eventType;

    /** JSON-serialized payload of the domain event. */
    @Column(name = "payload", nullable = false, columnDefinition = "TEXT")
    private String payload;

    /** False until the publisher successfully delivers to Kafka. */
    @Column(name = "published", nullable = false)
    private boolean published;

    /** Number of failed delivery attempts. */
    @Column(name = "attempts", nullable = false)
    private int attempts;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(name = "last_error", length = 512)
    private String lastError;

    protected OutboxEvent() {}

    public OutboxEvent(UUID id, String topic, String aggregateId,
                       String eventType, String payload) {
        this.id          = id;
        this.topic       = topic;
        this.aggregateId = aggregateId;
        this.eventType   = eventType;
        this.payload     = payload;
        this.published   = false;
        this.attempts    = 0;
        this.createdAt   = Instant.now();
    }

    public void markPublished() {
        this.published   = true;
        this.publishedAt = Instant.now();
        this.lastError   = null;
    }

    public void recordFailure(String error) {
        this.attempts++;
        this.lastError = error == null ? null :
            error.length() > 512 ? error.substring(0, 512) : error;
    }

    public UUID getId()          { return id; }
    public String getTopic()     { return topic; }
    public String getAggregateId(){ return aggregateId; }
    public String getEventType() { return eventType; }
    public String getPayload()   { return payload; }
    public boolean isPublished() { return published; }
    public int getAttempts()     { return attempts; }
    public Instant getCreatedAt(){ return createdAt; }
    public Instant getPublishedAt(){ return publishedAt; }
    public String getLastError() { return lastError; }
}
