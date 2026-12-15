package com.nexusgrid.order.infrastructure;

import com.nexusgrid.order.domain.OutboxEvent;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, UUID> {

    /**
     * Fetch the oldest unpublished outbox events for the publisher batch.
     * Max-attempts guard prevents poison-pill events from blocking delivery.
     */
    @Query("""
        SELECT o FROM OutboxEvent o
        WHERE o.published = false
          AND o.attempts < 10
        ORDER BY o.createdAt ASC
        """)
    List<OutboxEvent> findPendingEvents(Pageable pageable);

    /** Count unpublished events — exposed as a Prometheus gauge. */
    long countByPublishedFalse();
}
