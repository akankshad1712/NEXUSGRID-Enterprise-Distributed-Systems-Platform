package com.nexusgrid.payment.infrastructure;

import com.nexusgrid.payment.domain.PaymentRecord;
import com.nexusgrid.payment.domain.PaymentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PaymentRepository extends JpaRepository<PaymentRecord, UUID> {
    Optional<PaymentRecord> findByOrderId(UUID orderId);
    Optional<PaymentRecord> findByIdempotencyKey(String idempotencyKey);
    Page<PaymentRecord>     findByStatus(PaymentStatus status, Pageable pageable);
    long                    countByStatus(PaymentStatus status);
}
