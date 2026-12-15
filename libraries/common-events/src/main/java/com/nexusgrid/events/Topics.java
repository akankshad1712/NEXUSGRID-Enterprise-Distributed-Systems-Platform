package com.nexusgrid.events;

/**
 * Central registry of all Kafka topic names used across NEXUSGRID services.
 * Keeps topic names consistent and avoids magic strings.
 */
public final class Topics {

    private Topics() {}

    // Order domain
    public static final String ORDER_CREATED           = "nexusgrid.order.created";
    public static final String ORDER_CONFIRMED         = "nexusgrid.order.confirmed";
    public static final String ORDER_CANCELLED         = "nexusgrid.order.cancelled";

    // Inventory domain
    public static final String INVENTORY_RESERVE       = "nexusgrid.inventory.reserve";
    public static final String INVENTORY_RESERVED      = "nexusgrid.inventory.reserved";
    public static final String INVENTORY_RESERVE_FAILED= "nexusgrid.inventory.reserve-failed";
    public static final String INVENTORY_RELEASE       = "nexusgrid.inventory.release";

    // Payment domain
    public static final String PAYMENT_REQUEST         = "nexusgrid.payment.request";
    public static final String PAYMENT_PROCESSED       = "nexusgrid.payment.processed";

    // Notification domain
    public static final String NOTIFICATION_SEND       = "nexusgrid.notification.send";

    // Dead-letter queues (DLQ)
    public static final String DLQ_ORDER               = "nexusgrid.dlq.order";
    public static final String DLQ_INVENTORY           = "nexusgrid.dlq.inventory";
    public static final String DLQ_PAYMENT             = "nexusgrid.dlq.payment";
    public static final String DLQ_NOTIFICATION        = "nexusgrid.dlq.notification";
}
