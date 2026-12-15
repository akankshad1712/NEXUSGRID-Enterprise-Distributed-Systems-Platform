package com.nexusgrid.payment.application;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nexusgrid.events.PaymentProcessedEvent;
import com.nexusgrid.events.Topics;
import com.nexusgrid.payment.api.PaymentResponse;
import com.nexusgrid.payment.api.SimulatePaymentRequest;
import com.nexusgrid.payment.domain.PaymentRecord;
import com.nexusgrid.payment.domain.PaymentStatus;
import com.nexusgrid.payment.infrastructure.PaymentRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final PaymentRepository           paymentRepo;
    private final KafkaTemplate<String, String> kafka;
    private final ObjectMapper                mapper;
    private final Counter                     approvedCounter;
    private final Counter                     declinedCounter;

    public PaymentService(PaymentRepository paymentRepo,
                           KafkaTemplate<String, String> kafka,
                           ObjectMapper mapper,
                           MeterRegistry registry) {
        this.paymentRepo      = paymentRepo;
        this.kafka            = kafka;
        this.mapper           = mapper;
        this.approvedCounter  = Counter.builder("nexusgrid.payments.approved")
            .description("Approved payments").register(registry);
        this.declinedCounter  = Counter.builder("nexusgrid.payments.declined")
            .description("Declined payments").register(registry);
    }

    /**
     * Simulates payment processing and publishes result to Kafka.
     * Idempotent: returns existing result if orderId already processed.
     */
    @Transactional
    public PaymentResponse processPayment(SimulatePaymentRequest req, String idempotencyKey) {
        // Idempotency guard on orderId
        Optional<PaymentRecord> existing = paymentRepo.findByOrderId(req.orderId());
        if (existing.isPresent()) {
            log.info("Duplicate payment request for orderId={} — returning cached result", req.orderId());
            return PaymentResponse.from(existing.get(), true);
        }

        PaymentRecord record = PaymentRecord.simulate(req.orderId(), req.customerId(), req.amount(), idempotencyKey);
        paymentRepo.save(record);

        publishResult(record);

        if (record.isApproved()) {
            approvedCounter.increment();
            log.info("Payment APPROVED orderId={} amount={}", req.orderId(), req.amount());
        } else {
            declinedCounter.increment();
            log.warn("Payment DECLINED orderId={} reason={}", req.orderId(), record.getFailureReason());
        }

        return PaymentResponse.from(record, false);
    }

    @Transactional(readOnly = true)
    public Optional<PaymentResponse> getByOrderId(UUID orderId) {
        return paymentRepo.findByOrderId(orderId).map(r -> PaymentResponse.from(r, false));
    }

    @Transactional(readOnly = true)
    public PaymentStats getStats() {
        return new PaymentStats(
            paymentRepo.countByStatus(PaymentStatus.APPROVED),
            paymentRepo.countByStatus(PaymentStatus.DECLINED)
        );
    }

    // ── Saga callback ──────────────────────────────────────────────────────

    /**
     * Called by the Kafka consumer when inventory is reserved and payment is requested.
     */
    @Transactional
    public void processFromSaga(UUID orderId, String customerId, java.math.BigDecimal amount) {
        var req = new SimulatePaymentRequest(orderId, customerId, amount);
        processPayment(req, "saga:" + orderId);
    }

    // ── Helpers ────────────────────────────────────────────────────────────

    private void publishResult(PaymentRecord record) {
        try {
            var evt = new PaymentProcessedEvent(
                UUID.randomUUID(), record.getOrderId(), record.getId(),
                record.getAmount(),
                record.isApproved() ? "APPROVED" : "DECLINED",
                record.getFailureReason(),
                Instant.now()
            );
            kafka.send(Topics.PAYMENT_PROCESSED, record.getOrderId().toString(), mapper.writeValueAsString(evt));
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize PaymentProcessedEvent for orderId={}", record.getOrderId(), e);
        }
    }

    public record PaymentStats(long approved, long declined) {}
}
