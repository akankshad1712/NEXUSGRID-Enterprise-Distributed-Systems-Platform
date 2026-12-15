package com.nexusgrid.order.application;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nexusgrid.events.InventoryReservationFailedEvent;
import com.nexusgrid.events.InventoryReservedEvent;
import com.nexusgrid.events.PaymentProcessedEvent;
import com.nexusgrid.events.Topics;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Kafka consumer that drives the Order Saga state machine.
 *
 * <p>Idempotency: the state transition methods in {@link OrderService} are
 * naturally idempotent — they guard against illegal transitions via the status
 * field, so duplicate events are silently discarded.
 */
@Component
public class SagaConsumer {

    private static final Logger log = LoggerFactory.getLogger(SagaConsumer.class);

    private final OrderService orderService;
    private final ObjectMapper mapper;

    public SagaConsumer(OrderService orderService, ObjectMapper mapper) {
        this.orderService = orderService;
        this.mapper       = mapper;
    }

    @KafkaListener(
        topics     = Topics.INVENTORY_RESERVED,
        groupId    = "order-service-saga",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void onInventoryReserved(ConsumerRecord<String, String> record,
                                    Acknowledgment ack) {
        try {
            var evt = mapper.readValue(record.value(), InventoryReservedEvent.class);
            log.info("Saga: inventory reserved for orderId={}", evt.orderId());
            orderService.onInventoryReserved(evt.orderId());
            ack.acknowledge();
        } catch (Exception ex) {
            log.error("SagaConsumer.onInventoryReserved failed record={} error={}",
                      record.key(), ex.getMessage(), ex);
            // Do NOT ack → will be retried or sent to DLQ by the error handler
            throw new RuntimeException(ex);
        }
    }

    @KafkaListener(
        topics     = Topics.INVENTORY_RESERVE_FAILED,
        groupId    = "order-service-saga",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void onInventoryFailed(ConsumerRecord<String, String> record,
                                  Acknowledgment ack) {
        try {
            var evt = mapper.readValue(record.value(), InventoryReservationFailedEvent.class);
            log.warn("Saga: inventory failed for orderId={} reason={}", evt.orderId(), evt.reason());
            orderService.onInventoryFailed(evt.orderId(), evt.reason());
            ack.acknowledge();
        } catch (Exception ex) {
            log.error("SagaConsumer.onInventoryFailed error={}", ex.getMessage(), ex);
            throw new RuntimeException(ex);
        }
    }

    @KafkaListener(
        topics     = Topics.PAYMENT_PROCESSED,
        groupId    = "order-service-saga",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void onPaymentProcessed(ConsumerRecord<String, String> record,
                                   Acknowledgment ack) {
        try {
            var evt = mapper.readValue(record.value(), PaymentProcessedEvent.class);
            UUID orderId = evt.orderId();
            if ("APPROVED".equals(evt.status())) {
                log.info("Saga: payment approved for orderId={}", orderId);
                orderService.onPaymentApproved(orderId);
            } else {
                log.warn("Saga: payment declined for orderId={} reason={}", orderId, evt.failureReason());
                orderService.onPaymentDeclined(orderId, evt.failureReason());
            }
            ack.acknowledge();
        } catch (Exception ex) {
            log.error("SagaConsumer.onPaymentProcessed error={}", ex.getMessage(), ex);
            throw new RuntimeException(ex);
        }
    }
}
