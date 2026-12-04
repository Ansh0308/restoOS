package com.restoos.shared.contract;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Cross-module contract between Phase 3 ERP Inventory (T-06.1) and Purchasing/Wastage (T-06.2).
 * Implemented by com.restoos.erp.inventory when present; simulated in dev/test by PurchasingFallbackConfiguration.
 */
public interface InventoryContract {

    List<InventoryItemView> listActiveItems();

    Optional<InventoryItemView> findItem(Long inventoryItemId);

    InventoryItemView recordGoodsReceipt(
            Long inventoryItemId,
            BigDecimal receivedQty,
            BigDecimal unitCost,
            Long goodsReceiptId,
            Long staffId
    );

    InventoryItemView recordWastageDeduction(
            Long inventoryItemId,
            BigDecimal wastageQty,
            Long wastageLogId,
            Long staffId,
            String reason
    );

    InventoryItemView recordStockAdjustment(
            Long inventoryItemId,
            BigDecimal quantityDelta,
            Long adjustmentId,
            Long staffId,
            String reason
    );

    record InventoryItemView(
            Long id,
            String name,
            String unitSymbol,
            BigDecimal currentQty,
            BigDecimal reorderLevel,
            BigDecimal lastUnitCost,
            boolean active
    ) {
    }
}
