package com.nexusgrid.payment.api;

import com.nexusgrid.payment.domain.PaymentRecord;
import com.nexusgrid.payment.domain.PaymentStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PaymentResponse(
    UUID          id,
    UUID          orderId,
    String        customerId,
    BigDecimal    amount,
    PaymentStatus status,
    String        failureReason,
    Instant       createdAt,
    boolean       replayed
) {
    public static PaymentResponse from(PaymentRecord r, boolean replayed) {
        return new PaymentResponse(
            r.getId(), r.getOrderId(), r.getCustomerId(), r.getAmount(),
            r.getStatus(), r.getFailureReason(), r.getCreatedAt(), replayed
        );
    }
}
