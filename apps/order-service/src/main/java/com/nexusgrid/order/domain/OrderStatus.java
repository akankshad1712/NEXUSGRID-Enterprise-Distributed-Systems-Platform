package com.nexusgrid.order.domain;

/**
 * State machine for an order's lifecycle in the distributed Saga.
 *
 * <pre>
 * PENDING → CONFIRMING_INVENTORY → CONFIRMING_PAYMENT → CONFIRMED
 *         ↘ CANCELLED (inventory failed)
 *                                 ↘ CANCELLED (payment declined)
 * </pre>
 */
public enum OrderStatus {
    /** Order created; waiting for the Saga to start. */
    PENDING,
    /** Inventory reservation requested; waiting for inventory-service response. */
    CONFIRMING_INVENTORY,
    /** Inventory reserved; payment requested; waiting for payment-service response. */
    CONFIRMING_PAYMENT,
    /** Payment approved; order complete. */
    CONFIRMED,
    /** Order cancelled due to inventory shortage or payment failure. */
    CANCELLED
}
