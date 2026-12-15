package com.nexusgrid.inventory.api;

import jakarta.validation.constraints.NotBlank;

public record AdjustStockRequest(
    @NotBlank(message = "sku is required") String sku,
    String productName,
    int    delta   // positive = add stock, negative = remove
) {}
