package com.nexusgrid.order.api;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record CreateOrderRequest(
    @NotBlank(message = "customerId is required")                     String customerId,
    @NotBlank(message = "sku is required")                            String sku,
    @Min(value = 1,    message = "quantity must be at least 1")
    @Max(value = 10000, message = "quantity must be at most 10000")   int    quantity,
    @NotNull(message = "amount is required")
    @DecimalMin(value = "0.01", message = "amount must be positive")  BigDecimal amount
) {}
