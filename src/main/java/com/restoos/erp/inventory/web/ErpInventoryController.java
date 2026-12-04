package com.restoos.erp.inventory.web;

import com.restoos.erp.inventory.domain.InventoryItem;
import com.restoos.erp.inventory.domain.StockMovement;
import com.restoos.erp.inventory.domain.StockMovementType;
import com.restoos.erp.inventory.domain.UnitOfMeasure;
import com.restoos.erp.inventory.service.InventoryService;
import com.restoos.identity.service.StaffPrincipal;
import com.restoos.shared.domain.DomainException;
import com.restoos.shared.web.ApiErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Phase 3 ERP Inventory API (FR-032, SUP-INV-001).
 */
@RestController
@RequestMapping("/api/erp/inventory")
@PreAuthorize("hasAnyRole('MANAGER', 'OWNER')")
public class ErpInventoryController {

    private final InventoryService inventoryService;

    public ErpInventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping("/units")
    public List<UnitOfMeasure> listUnits() {
        return inventoryService.listUnits();
    }

    @GetMapping("/items")
    public List<InventoryItemView> listItems() {
        return inventoryService.listItems().stream().map(InventoryItemView::from).toList();
    }

    @GetMapping("/low-stock")
    public List<InventoryItemView> listLowStock() {
        return inventoryService.listLowStockItems().stream().map(InventoryItemView::from).toList();
    }

    @GetMapping("/movements")
    public List<StockMovement> listMovements() {
        return inventoryService.listRecentMovements();
    }

    @PostMapping("/items")
    public ResponseEntity<InventoryItemView> createItem(
            @Valid @RequestBody CreateInventoryItemRequest request,
            @AuthenticationPrincipal StaffPrincipal principal
    ) {
        Long staffId = principal != null ? principal.getStaffId() : 1L;
        InventoryItem created = inventoryService.createItem(
                request.sku(),
                request.name(),
                request.unitCode(),
                request.initialQty(),
                request.reorderLevel(),
                request.unitCost(),
                staffId
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(InventoryItemView.from(created));
    }

    @PostMapping("/items/{itemId}/receive")
    public InventoryItemView receiveStock(
            @PathVariable Long itemId,
            @Valid @RequestBody ReceiveStockRequest request,
            @AuthenticationPrincipal StaffPrincipal principal
    ) {
        Long staffId = principal != null ? principal.getStaffId() : 1L;
        return InventoryItemView.from(inventoryService.receiveStock(itemId, request.quantity(), request.note(), staffId));
    }

    @PostMapping("/items/{itemId}/adjust")
    public InventoryItemView adjustStock(
            @PathVariable Long itemId,
            @Valid @RequestBody AdjustStockRequest request,
            @AuthenticationPrincipal StaffPrincipal principal
    ) {
        Long staffId = principal != null ? principal.getStaffId() : 1L;
        return InventoryItemView.from(inventoryService.recordWastageOrAdjustment(
                itemId, request.quantity(), request.movementType(), request.note(), staffId));
    }

    @ExceptionHandler(DomainException.class)
    public ResponseEntity<ApiErrorResponse> handleDomain(DomainException ex, HttpServletRequest request) {
        return ResponseEntity.status(ex.getStatus())
                .body(new ApiErrorResponse(
                        Instant.now(), ex.getStatus().value(), ex.getErrorCode(), ex.getMessage(), request.getRequestURI(), Map.of()));
    }

    public record CreateInventoryItemRequest(
            @NotBlank String sku,
            @NotBlank String name,
            @NotBlank String unitCode,
            BigDecimal initialQty,
            BigDecimal reorderLevel,
            BigDecimal unitCost
    ) {
    }

    public record ReceiveStockRequest(
            @NotNull @DecimalMin("0.001") BigDecimal quantity,
            String note
    ) {
    }

    public record AdjustStockRequest(
            @NotNull BigDecimal quantity,
            @NotNull StockMovementType movementType,
            String note
    ) {
    }

    public record InventoryItemView(
            Long id,
            String sku,
            String name,
            String unitCode,
            BigDecimal currentQty,
            BigDecimal reservedQty,
            BigDecimal availableQty,
            BigDecimal reorderLevel,
            BigDecimal unitCost,
            boolean lowStock
    ) {
        public static InventoryItemView from(InventoryItem item) {
            return new InventoryItemView(
                    item.getId(),
                    item.getSku(),
                    item.getName(),
                    item.getUnit().getCode(),
                    item.getCurrentQty(),
                    item.getReservedQty(),
                    item.getAvailableQty(),
                    item.getReorderLevel(),
                    item.getUnitCost(),
                    item.isLowStock()
            );
        }
    }
}
