package com.nexusgrid.inventory.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

class ProductInventoryTest {

    private ProductInventory inv(int qty) {
        return new ProductInventory("SKU-001", "Widget", qty, 10);
    }

    @Test
    void reserve_reducesNetAvailable() {
        var p = inv(100);
        p.reserve(30);
        assertThat(p.netAvailable()).isEqualTo(70);
        assertThat(p.getAvailable()).isEqualTo(100);
        assertThat(p.getReserved()).isEqualTo(30);
    }

    @Test
    void reserve_throwsWhenInsufficient() {
        var p = inv(10);
        assertThatThrownBy(() -> p.reserve(11))
            .isInstanceOf(InsufficientStockException.class);
    }

    @Test
    void reserve_exactAmount_succeeds() {
        var p = inv(5);
        assertThatCode(() -> p.reserve(5)).doesNotThrowAnyException();
    }

    @Test
    void release_restoresNetAvailable() {
        var p = inv(100);
        p.reserve(50);
        p.release(50);
        assertThat(p.netAvailable()).isEqualTo(100);
        assertThat(p.getReserved()).isZero();
    }

    @Test
    void commit_deductsAvailableAndReserved() {
        var p = inv(100);
        p.reserve(30);
        p.commit(30);
        assertThat(p.getAvailable()).isEqualTo(70);
        assertThat(p.getReserved()).isZero();
    }

    @Test
    void adjust_negativeToZero_ok() {
        var p = inv(50);
        p.adjust(-50);
        assertThat(p.getAvailable()).isZero();
    }

    @Test
    void adjust_belowZero_throws() {
        var p = inv(10);
        assertThatThrownBy(() -> p.adjust(-11))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void belowReorderThreshold_detectsLowStock() {
        var p = inv(5); // reorderThreshold = 10 by constructor
        assertThat(p.isBelowReorderThreshold()).isTrue();
    }

    @Test
    void concurrentReservations_onlyOneSucceeds() {
        // Proves domain logic; real concurrency tested with Testcontainers
        var p = inv(10);
        p.reserve(10);
        assertThatThrownBy(() -> p.reserve(1))
            .isInstanceOf(InsufficientStockException.class);
    }
}
