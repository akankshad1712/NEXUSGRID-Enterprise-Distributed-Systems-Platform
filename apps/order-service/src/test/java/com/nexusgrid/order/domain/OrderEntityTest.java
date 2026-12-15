package com.nexusgrid.order.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OrderEntityTest {

    private OrderEntity newOrder() {
        return new OrderEntity(UUID.randomUUID(), "cust-1", "SKU-001", 2, new BigDecimal("29.99"), "key-1");
    }

    @Test
    void initialStatus_isPending() {
        assertThat(newOrder().getStatus()).isEqualTo(OrderStatus.PENDING);
    }

    @Test
    void startInventoryConfirmation_transitionsFromPending() {
        var o = newOrder();
        o.startInventoryConfirmation();
        assertThat(o.getStatus()).isEqualTo(OrderStatus.CONFIRMING_INVENTORY);
    }

    @Test
    void startInventoryConfirmation_failsIfNotPending() {
        var o = newOrder();
        o.startInventoryConfirmation();
        assertThatThrownBy(o::startInventoryConfirmation)
            .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void fullHappyPath_pendingToConfirmed() {
        var o = newOrder();
        o.startInventoryConfirmation();
        o.startPaymentConfirmation();
        o.confirm();
        assertThat(o.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
    }

    @Test
    void cancel_fromConfirmingInventory() {
        var o = newOrder();
        o.startInventoryConfirmation();
        o.cancel("No stock");
        assertThat(o.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(o.getCancellationReason()).contains("No stock");
    }

    @Test
    void cancel_confirmedOrder_throwsException() {
        var o = newOrder();
        o.startInventoryConfirmation();
        o.startPaymentConfirmation();
        o.confirm();
        assertThatThrownBy(() -> o.cancel("oops"))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("confirmed");
    }

    @Test
    void version_startsAtZero() {
        assertThat(newOrder().getVersion()).isZero();
    }
}
