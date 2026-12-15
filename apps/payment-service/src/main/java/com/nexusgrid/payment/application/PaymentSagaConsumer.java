package com.nexusgrid.payment.application;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nexusgrid.events.PaymentRequestedEvent;
import com.nexusgrid.events.Topics;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

/**
 * Kafka consumer: triggers payment when inventory is reserved.
 *
 * <p>The InventoryReservedEvent doesn't carry the customer or amount — the
 * payment-service must look those up. For this simulation we store both in
 * the PAYMENT_REQUEST topic payload (sent by order-service's future
 * payment-request publisher). For now, we listen directly to
 * INVENTORY_RESERVED and use the amount from the event chain.
 *
 * <p>Alternative cleaner design: order-service publishes PAYMENT_REQUEST
 * after receiving INVENTORY_RESERVED. For Phase 2 implementation we listen
 * on PAYMENT_REQUEST topic which carries full context.
 */
@Component
public class PaymentSagaConsumer {

    private static final Logger log = LoggerFactory.getLogger(PaymentSagaConsumer.class);

    private final PaymentService paymentService;
    private final ObjectMapper   mapper;

    public PaymentSagaConsumer(PaymentService paymentService, ObjectMapper mapper) {
        this.paymentService = paymentService;
        this.mapper         = mapper;
    }

    @KafkaListener(
        topics     = Topics.PAYMENT_REQUEST,
        groupId    = "payment-service-saga",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void onPaymentRequest(ConsumerRecord<String, String> record, Acknowledgment ack) {
        try {
            var evt = mapper.readValue(record.value(), PaymentRequestedEvent.class);
            log.info("Payment: processing for orderId={} amount={}", evt.orderId(), evt.amount());
            paymentService.processFromSaga(evt.orderId(), evt.customerId(), evt.amount());
            ack.acknowledge();
        } catch (Exception ex) {
            log.error("PaymentSagaConsumer failed key={} error={}", record.key(), ex.getMessage(), ex);
            throw new RuntimeException(ex);
        }
    }
}
