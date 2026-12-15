package com.nexusgrid.inventory.application;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nexusgrid.events.OrderCancelledEvent;
import com.nexusgrid.events.OrderConfirmedEvent;
import com.nexusgrid.events.OrderCreatedEvent;
import com.nexusgrid.events.Topics;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

/**
 * Kafka consumer that drives inventory operations as part of the Order Saga.
 *
 * <ul>
 *   <li>ORDER_CREATED → reserve stock
 *   <li>ORDER_CANCELLED → release (compensate) stock
 * </ul>
 */
@Component
public class InventorySagaConsumer {

    private static final Logger log = LoggerFactory.getLogger(InventorySagaConsumer.class);

    private final InventoryService inventoryService;
    private final ObjectMapper     mapper;

    public InventorySagaConsumer(InventoryService inventoryService, ObjectMapper mapper) {
        this.inventoryService = inventoryService;
        this.mapper           = mapper;
    }

    @KafkaListener(
        topics     = Topics.ORDER_CREATED,
        groupId    = "inventory-service-saga",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void onOrderCreated(ConsumerRecord<String, String> record, Acknowledgment ack) {
        try {
            var evt = mapper.readValue(record.value(), OrderCreatedEvent.class);
            log.info("Inventory: processing reservation for orderId={} sku={} qty={}",
                     evt.orderId(), evt.sku(), evt.quantity());
            inventoryService.reserve(evt.orderId(), evt.sku(), evt.quantity());
            ack.acknowledge();
        } catch (Exception ex) {
            log.error("InventorySagaConsumer.onOrderCreated failed key={} error={}",
                      record.key(), ex.getMessage(), ex);
            throw new RuntimeException(ex);
        }
    }

    @KafkaListener(
        topics     = Topics.ORDER_CONFIRMED,
        groupId    = "inventory-service-saga",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void onOrderConfirmed(ConsumerRecord<String, String> record, Acknowledgment ack) {
        try {
            var evt = mapper.readValue(record.value(), OrderConfirmedEvent.class);
            log.info("Inventory: committing reservation for orderId={}", evt.orderId());
            // SKU/quantity are resolved from the reservation ledger inside the service.
            inventoryService.commit(evt.orderId(), "", 0);
            ack.acknowledge();
        } catch (Exception ex) {
            log.error("InventorySagaConsumer.onOrderConfirmed failed key={} error={}",
                      record.key(), ex.getMessage(), ex);
            throw new RuntimeException(ex);
        }
    }

    @KafkaListener(
        topics     = Topics.ORDER_CANCELLED,
        groupId    = "inventory-service-saga",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void onOrderCancelled(ConsumerRecord<String, String> record, Acknowledgment ack) {
        try {
            var evt = mapper.readValue(record.value(), OrderCancelledEvent.class);
            log.info("Inventory: releasing reservation for orderId={}", evt.orderId());
            // We need sku + qty — stored in reservation record; service handles lookup
            // Here we pass empty strings; service resolves from ReservationRecord
            inventoryService.release(evt.orderId(), "", 0);
            ack.acknowledge();
        } catch (Exception ex) {
            log.error("InventorySagaConsumer.onOrderCancelled failed key={} error={}",
                      record.key(), ex.getMessage(), ex);
            throw new RuntimeException(ex);
        }
    }
}
