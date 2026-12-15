package com.nexusgrid.order.api;

import com.nexusgrid.order.domain.OrderEntity;
import com.nexusgrid.order.domain.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * DTO returned from every Order API endpoint.
 */
public record OrderResponse(
    UUID        orderId,
    String      customerId,
    String      sku,
    int         quantity,
    BigDecimal  amount,
    OrderStatus status,
    String      cancellationReason,
    Instant     createdAt,
    Instant     updatedAt,
    boolean     replayed
) {
    public static OrderResponse from(OrderEntity e, boolean replayed) {
        return new OrderResponse(
            e.getId(), e.getCustomerId(), e.getSku(), e.getQuantity(), e.getAmount(),
            e.getStatus(), e.getCancellationReason(), e.getCreatedAt(), e.getUpdatedAt(),
            replayed
        );
    }
}
