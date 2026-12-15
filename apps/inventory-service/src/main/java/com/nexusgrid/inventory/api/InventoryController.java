package com.nexusgrid.inventory.api;

import com.nexusgrid.inventory.application.InventoryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','OPERATOR')")
    public List<InventoryResponse> listAll() {
        return inventoryService.getAllStock();
    }

    @GetMapping("/{sku}")
    @PreAuthorize("hasAnyRole('ADMIN','OPERATOR','CUSTOMER')")
    public ResponseEntity<InventoryResponse> getBySku(@PathVariable String sku) {
        return inventoryService.getStock(sku)
            .map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/low-stock")
    @PreAuthorize("hasAnyRole('ADMIN','OPERATOR')")
    public List<InventoryResponse> getLowStock() {
        return inventoryService.getLowStock();
    }

    @PostMapping("/adjust")
    @PreAuthorize("hasAnyRole('ADMIN','OPERATOR')")
    public ResponseEntity<InventoryResponse> adjust(@Valid @RequestBody AdjustStockRequest req) {
        return ResponseEntity.status(HttpStatus.OK).body(inventoryService.adjustStock(req));
    }

    @PostMapping("/seed")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<InventoryResponse> seed(
            @RequestParam String sku,
            @RequestParam(defaultValue = "") String productName,
            @RequestParam int quantity,
            @RequestParam(defaultValue = "10") int reorderThreshold) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(inventoryService.seedStock(sku, productName.isBlank() ? sku : productName, quantity, reorderThreshold));
    }

    @PostMapping("/{sku}/reserve")
    @PreAuthorize("hasAnyRole('ADMIN','OPERATOR')")
    public ResponseEntity<Map<String, String>> reserve(
            @PathVariable String sku,
            @RequestParam String orderId,
            @RequestParam int quantity) {
        inventoryService.reserve(java.util.UUID.fromString(orderId), sku, quantity);
        return ResponseEntity.accepted().body(Map.of("status", "reservation_initiated"));
    }
}
