package com.nexusgrid.payment.api;

import com.nexusgrid.payment.application.PaymentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    /**
     * Simulate a payment for an order.
     * Idempotent — same orderId always returns the same result.
     */
    @PostMapping("/simulate")
    @PreAuthorize("hasAnyRole('ADMIN','OPERATOR','CUSTOMER')")
    public ResponseEntity<PaymentResponse> simulate(
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody SimulatePaymentRequest req) {
        var response = paymentService.processPayment(req, idempotencyKey);
        HttpStatus status = response.replayed() ? HttpStatus.OK : HttpStatus.CREATED;
        return ResponseEntity.status(status).body(response);
    }

    @GetMapping("/order/{orderId}")
    @PreAuthorize("hasAnyRole('ADMIN','OPERATOR','CUSTOMER')")
    public ResponseEntity<PaymentResponse> getByOrder(@PathVariable UUID orderId) {
        return paymentService.getByOrderId(orderId)
            .map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/stats")
    @PreAuthorize("hasAnyRole('ADMIN','OPERATOR')")
    public PaymentService.PaymentStats stats() {
        return paymentService.getStats();
    }
}
