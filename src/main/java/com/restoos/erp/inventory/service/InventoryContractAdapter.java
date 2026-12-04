package com.restoos.erp.inventory.service;

import com.restoos.erp.inventory.domain.InventoryItem;
import com.restoos.erp.inventory.domain.StockMovementType;
import com.restoos.erp.inventory.repository.InventoryItemRepository;
import com.restoos.shared.contract.InventoryContract;
import com.restoos.shared.domain.DomainException;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;

/**
 * Production implementation of {@link InventoryContract} backed by Phase 3 T-06.1 InventoryService (PostgreSQL V10).
 */
@Service
@Primary
public class InventoryContractAdapter implements InventoryContract {

    private final InventoryService inventoryService;
    private final InventoryItemRepository itemRepository;

    public InventoryContractAdapter(InventoryService inventoryService, InventoryItemRepository itemRepository) {
        this.inventoryService = inventoryService;
        this.itemRepository = itemRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<InventoryItemView> listActiveItems() {
        return inventoryService.listItems().stream()
                .map(InventoryContractAdapter::toView)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<InventoryItemView> findItem(Long inventoryItemId) {
        if (inventoryItemId == null) {
            return Optional.empty();
        }
        return itemRepository.findById(inventoryItemId)
                .filter(InventoryItem::isActive)
                .map(InventoryContractAdapter::toView);
    }

    @Override
    @Transactional
    public InventoryItemView recordGoodsReceipt(
            Long inventoryItemId,
            BigDecimal receivedQty,
            BigDecimal unitCost,
            Long goodsReceiptId,
            Long staffId
    ) {
        String note = goodsReceiptId != null ? "GRN #" + goodsReceiptId : "Goods Receipt";
        InventoryItem updated = inventoryService.receiveStock(inventoryItemId, receivedQty, note, staffId);
        if (unitCost != null && unitCost.compareTo(BigDecimal.ZERO) >= 0) {
            itemRepository.updateUnitCostAtomic(inventoryItemId, unitCost.setScale(2, RoundingMode.HALF_UP));
            updated = itemRepository.findById(inventoryItemId).orElseThrow();
        }
        return toView(updated);
    }

    @Override
    @Transactional
    public InventoryItemView recordWastageDeduction(
            Long inventoryItemId,
            BigDecimal wastageQty,
            Long wastageLogId,
            Long staffId,
            String reason
    ) {
        try {
            InventoryItem updated = inventoryService.recordWastageOrAdjustment(
                    inventoryItemId,
                    wastageQty,
                    StockMovementType.WASTAGE,
                    reason != null ? reason : "Wastage #" + wastageLogId,
                    staffId
            );
            return toView(updated);
        } catch (DomainException ex) {
            if ("INSUFFICIENT_AVAILABLE_STOCK".equals(ex.getErrorCode())) {
                throw DomainException.conflict("INSUFFICIENT_STOCK", ex.getMessage());
            }
            throw ex;
        }
    }

    @Override
    @Transactional
    public InventoryItemView recordStockAdjustment(
            Long inventoryItemId,
            BigDecimal quantityDelta,
            Long adjustmentId,
            Long staffId,
            String reason
    ) {
        try {
            InventoryItem updated = inventoryService.recordWastageOrAdjustment(
                    inventoryItemId,
                    quantityDelta,
                    StockMovementType.ADJUSTMENT,
                    reason != null ? reason : "Adjustment #" + adjustmentId,
                    staffId
            );
            return toView(updated);
        } catch (DomainException ex) {
            if ("INSUFFICIENT_AVAILABLE_STOCK".equals(ex.getErrorCode())) {
                throw DomainException.conflict("INSUFFICIENT_STOCK", ex.getMessage());
            }
            throw ex;
        }
    }

    private static InventoryItemView toView(InventoryItem item) {
        return new InventoryItemView(
                item.getId(),
                item.getName(),
                item.getUnit().getCode(),
                item.getCurrentQty(),
                item.getReorderLevel(),
                item.getUnitCost(),
                item.isActive()
        );
    }
}
