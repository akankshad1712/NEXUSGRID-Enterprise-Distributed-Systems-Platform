package com.nexusgrid.order.application;

import com.nexusgrid.order.domain.OutboxEvent;
import com.nexusgrid.order.infrastructure.OutboxEventRepository;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Transactional Outbox publisher.
 *
 * <p>Runs on a fixed delay and publishes up to {@code BATCH_SIZE} unpublished
 * outbox events to Kafka per execution. After a successful Kafka send it marks
 * the row published inside the same transaction that loaded it.
 *
 * <p>Crash safety: if the app dies after a Kafka send but before the DB commit,
 * the row stays unpublished and will be retried on restart.  Consumers must
 * be idempotent because we have at-least-once delivery.
 *
 * <p>Poison-pill guard: events that have failed 10+ times are skipped.
 */
@Component
public class OutboxPublisher {

    private static final Logger log       = LoggerFactory.getLogger(OutboxPublisher.class);
    private static final int    BATCH_SIZE = 100;

    private final OutboxEventRepository outboxRepo;
    private final KafkaTemplate<String, String> kafka;

    public OutboxPublisher(OutboxEventRepository outboxRepo,
                           KafkaTemplate<String, String> kafka,
                           MeterRegistry registry) {
        this.outboxRepo = outboxRepo;
        this.kafka      = kafka;
        // Expose pending outbox count as a Prometheus gauge
        Gauge.builder("nexusgrid.outbox.pending", outboxRepo, OutboxEventRepository::countByPublishedFalse)
             .description("Number of unpublished outbox events")
             .register(registry);
    }

    @Scheduled(fixedDelayString = "${nexusgrid.outbox.publish-interval-ms:500}")
    @Transactional
    public void publish() {
        List<OutboxEvent> pending =
            outboxRepo.findPendingEvents(PageRequest.of(0, BATCH_SIZE));

        if (pending.isEmpty()) return;

        log.debug("OutboxPublisher processing {} events", pending.size());

        for (OutboxEvent evt : pending) {
            try {
                kafka.send(evt.getTopic(), evt.getAggregateId(), evt.getPayload()).get();
                evt.markPublished();
                log.debug("Published outbox event id={} topic={}", evt.getId(), evt.getTopic());
            } catch (Exception ex) {
                evt.recordFailure(ex.getMessage());
                log.warn("Failed to publish outbox event id={} attempt={} error={}",
                         evt.getId(), evt.getAttempts(), ex.getMessage());
            }
            outboxRepo.save(evt);
        }
    }
}
