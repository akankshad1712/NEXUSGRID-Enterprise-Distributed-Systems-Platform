package com.nexusgrid.inventory.infrastructure;

import com.nexusgrid.inventory.domain.ReservationRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ReservationRepository extends JpaRepository<ReservationRecord, Long> {
    Optional<ReservationRecord> findByOrderId(UUID orderId);
    boolean existsByOrderId(UUID orderId);
}
