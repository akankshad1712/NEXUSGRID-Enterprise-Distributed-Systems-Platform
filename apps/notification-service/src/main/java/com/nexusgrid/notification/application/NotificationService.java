package com.nexusgrid.notification.application;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Notification dispatch service.
 *
 * <p>In this implementation notifications are logged and held in a bounded
 * in-memory buffer (last 500 events). A production version would call an
 * email/SMS provider via its own transactional outbox.
 */
@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);
    private static final int    MAX_BUFFER = 500;

    private final Queue<NotificationRecord> buffer  = new ConcurrentLinkedQueue<>();
    private final Counter                   sentCounter;

    public NotificationService(MeterRegistry registry) {
        this.sentCounter = Counter.builder("nexusgrid.notifications.sent")
            .description("Total notifications sent").register(registry);
    }

    public void send(String type, String customerId, String subject, String body) {
        var record = new NotificationRecord(
            UUID.randomUUID(), type, customerId, subject, body, Instant.now());

        // Drain oldest if buffer full
        while (buffer.size() >= MAX_BUFFER) buffer.poll();
        buffer.add(record);
        sentCounter.increment();

        log.info("NOTIFICATION type={} recipient={} subject={}", type, customerId, subject);
    }

    public List<NotificationRecord> recentNotifications() {
        var list = List.copyOf(buffer);
        return list.reversed();   // most recent first
    }

    public long totalSent() {
        return (long) sentCounter.count();
    }
}
