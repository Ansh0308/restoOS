package com.restoos.erp.purchasing.fixture;

import com.restoos.shared.contract.InventoryContract;
import com.restoos.shared.domain.DomainException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Dev/test InventoryContract fallback used when Ansh's T-06.1 inventory module has not been merged yet.
 * Never active in production (guarded by @Profile({"dev", "test"}) and @ConditionalOnMissingBean).
 */
public class InMemoryInventoryFixtureService implements InventoryContract {

    private final Map<Long, InventoryItemView> items = new ConcurrentHashMap<>();

    public InMemoryInventoryFixtureService() {
        seed(1L, "Fresh Paneer Block", "kg", new BigDecimal("18.000"), new BigDecimal("5.000"), new BigDecimal("320.00"));
        seed(2L, "Aged Basmati Rice", "kg", new BigDecimal("40.000"), new BigDecimal("10.000"), new BigDecimal("115.00"));
        seed(3L, "Whole Wheat Flour (Atta)", "kg", new BigDecimal("35.000"), new BigDecimal("10.000"), new BigDecimal("52.00"));
        seed(4L, "Cultured Cooking Butter", "kg", new BigDecimal("12.000"), new BigDecimal("4.000"), new BigDecimal("540.00"));
        seed(5L, "Fresh Lime", "kg", new BigDecimal("8.000"), new BigDecimal("3.000"), new BigDecimal("95.00"));
    }

    private void seed(long id, String name, String unit, BigDecimal qty, BigDecimal reorder, BigDecimal cost) {
        items.put(id, new InventoryItemView(
                id, name, unit,
                qty.setScale(3, RoundingMode.HALF_UP),
                reorder.setScale(3, RoundingMode.HALF_UP),
                cost.setScale(2, RoundingMode.HALF_UP),
                true
        ));
    }

    @Override
    public List<InventoryItemView> listActiveItems() {
        return items.values().stream()
                .filter(InventoryItemView::active)
                .sorted(Comparator.comparing(InventoryItemView::id))
                .toList();
    }

    @Override
    public Optional<InventoryItemView> findItem(Long inventoryItemId) {
        if (inventoryItemId == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(items.get(inventoryItemId));
    }

    @Override
    public synchronized InventoryItemView recordGoodsReceipt(
            Long inventoryItemId,
            BigDecimal receivedQty,
            BigDecimal unitCost,
            Long goodsReceiptId,
            Long staffId
    ) {
        InventoryItemView existing = items.get(inventoryItemId);
        if (existing == null) {
            throw DomainException.notFound("INVENTORY_ITEM_NOT_FOUND", "Inventory item not found: " + inventoryItemId);
        }
        BigDecimal nextQty = existing.currentQty().add(receivedQty).setScale(3, RoundingMode.HALF_UP);
        BigDecimal nextCost = unitCost != null ? unitCost.setScale(2, RoundingMode.HALF_UP) : existing.lastUnitCost();
        InventoryItemView updated = new InventoryItemView(
                existing.id(), existing.name(), existing.unitSymbol(),
                nextQty, existing.reorderLevel(), nextCost, existing.active()
        );
        items.put(inventoryItemId, updated);
        return updated;
    }

    @Override
    public synchronized InventoryItemView recordWastageDeduction(
            Long inventoryItemId,
            BigDecimal wastageQty,
            Long wastageLogId,
            Long staffId,
            String reason
    ) {
        InventoryItemView existing = items.get(inventoryItemId);
        if (existing == null) {
            throw DomainException.notFound("INVENTORY_ITEM_NOT_FOUND", "Inventory item not found: " + inventoryItemId);
        }
        BigDecimal nextQty = existing.currentQty().subtract(wastageQty).setScale(3, RoundingMode.HALF_UP);
        if (nextQty.compareTo(BigDecimal.ZERO) < 0) {
            throw DomainException.conflict("INSUFFICIENT_STOCK",
                    "Cannot record wastage of " + wastageQty + " " + existing.unitSymbol()
                            + " for '" + existing.name() + "': available stock is " + existing.currentQty());
        }
        InventoryItemView updated = new InventoryItemView(
                existing.id(), existing.name(), existing.unitSymbol(),
                nextQty, existing.reorderLevel(), existing.lastUnitCost(), existing.active()
        );
        items.put(inventoryItemId, updated);
        return updated;
    }

    @Override
    public synchronized InventoryItemView recordStockAdjustment(
            Long inventoryItemId,
            BigDecimal quantityDelta,
            Long adjustmentId,
            Long staffId,
            String reason
    ) {
        InventoryItemView existing = items.get(inventoryItemId);
        if (existing == null) {
            throw DomainException.notFound("INVENTORY_ITEM_NOT_FOUND", "Inventory item not found: " + inventoryItemId);
        }
        BigDecimal nextQty = existing.currentQty().add(quantityDelta).setScale(3, RoundingMode.HALF_UP);
        if (nextQty.compareTo(BigDecimal.ZERO) < 0) {
            throw DomainException.conflict("INSUFFICIENT_STOCK",
                    "Stock adjustment would leave '" + existing.name() + "' negative (" + nextQty + ").");
        }
        InventoryItemView updated = new InventoryItemView(
                existing.id(), existing.name(), existing.unitSymbol(),
                nextQty, existing.reorderLevel(), existing.lastUnitCost(), existing.active()
        );
        items.put(inventoryItemId, updated);
        return updated;
    }
}
