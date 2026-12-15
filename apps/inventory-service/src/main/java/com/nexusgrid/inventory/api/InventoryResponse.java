package com.nexusgrid.inventory.api;

import com.nexusgrid.inventory.domain.ProductInventory;
import java.time.Instant;

public record InventoryResponse(
    Long    id,
    String  sku,
    String  productName,
    int     available,
    int     reserved,
    int     netAvailable,
    int     reorderThreshold,
    boolean belowReorderThreshold,
    Instant updatedAt
) {
    public static InventoryResponse from(ProductInventory p) {
        return new InventoryResponse(
            p.getId(), p.getSku(), p.getProductName(),
            p.getAvailable(), p.getReserved(), p.netAvailable(),
            p.getReorderThreshold(), p.isBelowReorderThreshold(),
            p.getUpdatedAt()
        );
    }
}
