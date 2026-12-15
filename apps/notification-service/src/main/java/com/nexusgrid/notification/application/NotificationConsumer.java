package com.nexusgrid.notification.application;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nexusgrid.events.OrderCancelledEvent;
import com.nexusgrid.events.OrderConfirmedEvent;
import com.nexusgrid.events.Topics;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

/**
 * Kafka consumer for notification triggers.
 *
 * <p>Idempotent: in-memory buffer naturally de-dupes by content.
 * A production version would track eventId to avoid duplicate sends.
 */
@Component
public class NotificationConsumer {

    private static final Logger log = LoggerFactory.getLogger(NotificationConsumer.class);

    private final NotificationService notificationService;
    private final ObjectMapper        mapper;

    public NotificationConsumer(NotificationService notificationService, ObjectMapper mapper) {
        this.notificationService = notificationService;
        this.mapper              = mapper;
    }

    @KafkaListener(
        topics     = Topics.ORDER_CONFIRMED,
        groupId    = "notification-service",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void onOrderConfirmed(ConsumerRecord<String, String> record, Acknowledgment ack) {
        try {
            var evt = mapper.readValue(record.value(), OrderConfirmedEvent.class);
            notificationService.send(
                "ORDER_CONFIRMED",
                evt.customerId(),
                "Your order has been confirmed!",
                "Order %s is confirmed and will be processed shortly.".formatted(evt.orderId())
            );
            ack.acknowledge();
        } catch (Exception ex) {
            log.error("NotificationConsumer.onOrderConfirmed error={}", ex.getMessage(), ex);
            throw new RuntimeException(ex);
        }
    }

    @KafkaListener(
        topics     = Topics.ORDER_CANCELLED,
        groupId    = "notification-service",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void onOrderCancelled(ConsumerRecord<String, String> record, Acknowledgment ack) {
        try {
            var evt = mapper.readValue(record.value(), OrderCancelledEvent.class);
            notificationService.send(
                "ORDER_CANCELLED",
                evt.customerId(),
                "Your order has been cancelled",
                "Order %s was cancelled. Reason: %s".formatted(evt.orderId(), evt.reason())
            );
            ack.acknowledge();
        } catch (Exception ex) {
            log.error("NotificationConsumer.onOrderCancelled error={}", ex.getMessage(), ex);
            throw new RuntimeException(ex);
        }
    }
}
