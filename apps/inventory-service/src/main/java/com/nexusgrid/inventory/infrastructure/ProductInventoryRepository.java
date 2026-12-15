package com.nexusgrid.inventory.infrastructure;

import com.nexusgrid.inventory.domain.ProductInventory;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProductInventoryRepository extends JpaRepository<ProductInventory, Long> {

    Optional<ProductInventory> findBySku(String sku);

    /**
     * Pessimistic write lock for concurrency-safe reservation.
     * SELECT … FOR UPDATE prevents two concurrent transactions from
     * over-committing the same stock row simultaneously.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM ProductInventory p WHERE p.sku = :sku")
    Optional<ProductInventory> findBySkuForUpdate(@Param("sku") String sku);

    @Query("SELECT p FROM ProductInventory p WHERE (p.available - p.reserved) <= p.reorderThreshold")
    List<ProductInventory> findLowStock();
}
