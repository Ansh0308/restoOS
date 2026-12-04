package com.restoos.erp.inventory.service;

import com.restoos.audit.ActorType;
import com.restoos.audit.AuditService;
import com.restoos.erp.inventory.domain.InventoryItem;
import com.restoos.erp.inventory.domain.StockMovement;
import com.restoos.erp.inventory.domain.StockMovementType;
import com.restoos.erp.inventory.domain.StockReservation;
import com.restoos.erp.inventory.domain.StockReservationStatus;
import com.restoos.erp.inventory.domain.UnitOfMeasure;
import com.restoos.erp.inventory.repository.InventoryItemRepository;
import com.restoos.erp.inventory.repository.StockMovementRepository;
import com.restoos.erp.inventory.repository.StockReservationRepository;
import com.restoos.erp.inventory.repository.UnitOfMeasureRepository;
import com.restoos.shared.domain.DomainException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * Core Phase 3 Inventory service (FR-032, SUP-INV-001).
 * Manages ingredients, units, atomic stock reservations/consumption/releases, and low-stock alerts.
 */
@Service
public class InventoryService {

    private final UnitOfMeasureRepository unitRepository;
    private final InventoryItemRepository itemRepository;
    private final StockMovementRepository movementRepository;
    private final StockReservationRepository reservationRepository;
    private final AuditService auditService;

    public InventoryService(
            UnitOfMeasureRepository unitRepository,
            InventoryItemRepository itemRepository,
            StockMovementRepository movementRepository,
            StockReservationRepository reservationRepository,
            AuditService auditService
    ) {
        this.unitRepository = unitRepository;
        this.itemRepository = itemRepository;
        this.movementRepository = movementRepository;
        this.reservationRepository = reservationRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<UnitOfMeasure> listUnits() {
        return unitRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<InventoryItem> listItems() {
        return itemRepository.findAllByActiveTrueOrderByNameAsc();
    }

    @Transactional(readOnly = true)
    public List<InventoryItem> listLowStockItems() {
        return itemRepository.findLowStockItems();
    }

    @Transactional(readOnly = true)
    public List<StockMovement> listRecentMovements() {
        return movementRepository.findTop50ByOrderByCreatedAtDesc();
    }

    @Transactional
    public InventoryItem createItem(
            String sku,
            String name,
            String unitCode,
            BigDecimal initialQty,
            BigDecimal reorderLevel,
            BigDecimal unitCost,
            Long actorStaffId
    ) {
        if (itemRepository.findBySkuIgnoreCase(sku.trim()).isPresent()) {
            throw DomainException.conflict("INVENTORY_SKU_EXISTS", "Inventory SKU already exists: " + sku);
        }
        UnitOfMeasure unit = unitRepository.findByCodeIgnoreCase(unitCode.trim())
                .orElseThrow(() -> DomainException.badRequest("UNIT_NOT_FOUND", "Unknown unit of measure: " + unitCode));

        BigDecimal safeInitial = initialQty != null ? initialQty : BigDecimal.ZERO;
        BigDecimal safeReorder = reorderLevel != null ? reorderLevel : BigDecimal.ZERO;
        BigDecimal safeCost = unitCost != null ? unitCost : BigDecimal.ZERO;
        if (safeInitial.compareTo(BigDecimal.ZERO) < 0
                || safeReorder.compareTo(BigDecimal.ZERO) < 0
                || safeCost.compareTo(BigDecimal.ZERO) < 0) {
            throw DomainException.badRequest("INVENTORY_INVALID_AMOUNT", "Quantities and unit cost must be non-negative.");
        }

        InventoryItem saved = itemRepository.save(new InventoryItem(
                sku.trim().toUpperCase(),
                name.trim(),
                unit,
                safeInitial,
                safeReorder,
                safeCost
        ));

        if (safeInitial.compareTo(BigDecimal.ZERO) > 0) {
            movementRepository.save(new StockMovement(
                    saved.getId(),
                    StockMovementType.RECEIPT,
                    safeInitial,
                    "INITIAL_STOCK",
                    saved.getId(),
                    "Opening inventory balance",
                    actorStaffId
            ));
        }

        auditService.record(
                ActorType.STAFF,
                actorStaffId,
                "INVENTORY_ITEM_CREATED",
                "InventoryItem",
                String.valueOf(saved.getId()),
                null,
                "{\"sku\":\"" + saved.getSku() + "\"}",
                "Created inventory item"
        );
        return saved;
    }

    @Transactional
    public InventoryItem receiveStock(Long itemId, BigDecimal quantity, String note, Long actorStaffId) {
        if (quantity == null || quantity.compareTo(BigDecimal.ZERO) <= 0) {
            throw DomainException.badRequest("INVENTORY_INVALID_QTY", "Receipt quantity must be positive.");
        }
        int updated = itemRepository.addStockAtomic(itemId, quantity);
        if (updated == 0) {
            throw DomainException.notFound("INVENTORY_ITEM_NOT_FOUND", "Active inventory item not found.");
        }
        movementRepository.save(new StockMovement(
                itemId,
                StockMovementType.RECEIPT,
                quantity,
                "GOODS_RECEIPT",
                itemId,
                note != null ? note : "Stock received",
                actorStaffId
        ));
        return itemRepository.findById(itemId).orElseThrow();
    }

    @Transactional
    public InventoryItem recordWastageOrAdjustment(
            Long itemId,
            BigDecimal quantity,
            StockMovementType movementType,
            String note,
            Long actorStaffId
    ) {
        if (quantity == null || quantity.compareTo(BigDecimal.ZERO) == 0) {
            throw DomainException.badRequest("INVENTORY_INVALID_QTY", "Adjustment quantity cannot be zero.");
        }
        if (movementType != StockMovementType.WASTAGE && movementType != StockMovementType.ADJUSTMENT) {
            throw DomainException.badRequest("INVENTORY_INVALID_MOVEMENT", "Only WASTAGE or ADJUSTMENT allowed here.");
        }

        BigDecimal delta;
        if (movementType == StockMovementType.WASTAGE) {
            BigDecimal deductQty = quantity.abs();
            int updated = itemRepository.deductUnreservedAtomic(itemId, deductQty);
            if (updated == 0) {
                throw DomainException.conflict("INSUFFICIENT_AVAILABLE_STOCK", "Insufficient unreserved stock for wastage deduction.");
            }
            delta = deductQty.negate();
        } else if (quantity.compareTo(BigDecimal.ZERO) > 0) {
            int updated = itemRepository.addStockAtomic(itemId, quantity);
            if (updated == 0) {
                throw DomainException.notFound("INVENTORY_ITEM_NOT_FOUND", "Active inventory item not found.");
            }
            delta = quantity;
        } else {
            BigDecimal deductQty = quantity.abs();
            int updated = itemRepository.deductUnreservedAtomic(itemId, deductQty);
            if (updated == 0) {
                throw DomainException.conflict("INSUFFICIENT_AVAILABLE_STOCK", "Insufficient unreserved stock for negative adjustment.");
            }
            delta = deductQty.negate();
        }

        movementRepository.save(new StockMovement(
                itemId,
                movementType,
                delta,
                "MANUAL",
                itemId,
                note != null ? note : movementType.name(),
                actorStaffId
        ));
        return itemRepository.findById(itemId).orElseThrow();
    }

    @Transactional
    public StockReservation reserveForOrder(
            Long orderId,
            Long orderItemId,
            Long inventoryItemId,
            BigDecimal quantity,
            Long actorStaffId
    ) {
        if (quantity == null || quantity.compareTo(BigDecimal.ZERO) <= 0) {
            throw DomainException.badRequest("INVENTORY_INVALID_QTY", "Reservation quantity must be positive.");
        }
        int updated = itemRepository.reserveStockAtomic(inventoryItemId, quantity);
        if (updated == 0) {
            throw DomainException.conflict("INSUFFICIENT_AVAILABLE_STOCK",
                    "Insufficient available stock to reserve for inventory item " + inventoryItemId);
        }
        StockReservation saved = reservationRepository.save(
                new StockReservation(inventoryItemId, orderId, orderItemId, quantity));
        movementRepository.save(new StockMovement(
                inventoryItemId,
                StockMovementType.RESERVE,
                quantity,
                "ORDER",
                orderId,
                "Reserved for order #" + orderId,
                actorStaffId
        ));
        return saved;
    }

    @Transactional
    public int consumeReservationsForOrder(Long orderId, Long actorStaffId) {
        List<StockReservation> open = reservationRepository.findByOrderIdAndStatus(orderId, StockReservationStatus.RESERVED);
        for (StockReservation res : open) {
            int updated = itemRepository.consumeReservedAtomic(res.getInventoryItemId(), res.getQuantity());
            if (updated == 0) {
                throw DomainException.conflict("STOCK_CONSUME_CONFLICT",
                        "Unable to consume reserved stock for reservation #" + res.getId());
            }
            res.markConsumed();
            reservationRepository.save(res);
            movementRepository.save(new StockMovement(
                    res.getInventoryItemId(),
                    StockMovementType.CONSUME,
                    res.getQuantity().negate(),
                    "ORDER",
                    orderId,
                    "Consumed for order #" + orderId,
                    actorStaffId
            ));
        }
        return open.size();
    }

    @Transactional
    public int releaseReservationsForOrder(Long orderId, Long actorStaffId, String reason) {
        List<StockReservation> open = reservationRepository.findByOrderIdAndStatus(orderId, StockReservationStatus.RESERVED);
        for (StockReservation res : open) {
            int updated = itemRepository.releaseReservedAtomic(res.getInventoryItemId(), res.getQuantity());
            if (updated == 0) {
                throw DomainException.conflict("STOCK_RELEASE_CONFLICT",
                        "Unable to release reserved stock for reservation #" + res.getId());
            }
            res.markReleased();
            reservationRepository.save(res);
            movementRepository.save(new StockMovement(
                    res.getInventoryItemId(),
                    StockMovementType.RELEASE,
                    res.getQuantity(),
                    "ORDER",
                    orderId,
                    reason != null ? reason : "Released reservation for order #" + orderId,
                    actorStaffId
            ));
        }
        return open.size();
    }
}

