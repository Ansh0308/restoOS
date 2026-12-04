package com.restoos.erp.purchasing.service;

import com.restoos.audit.ActorType;
import com.restoos.audit.AuditService;
import com.restoos.erp.purchasing.domain.AdjustmentType;
import com.restoos.erp.purchasing.domain.GoodsReceipt;
import com.restoos.erp.purchasing.domain.PurchaseOrder;
import com.restoos.erp.purchasing.domain.PurchaseOrderLine;
import com.restoos.erp.purchasing.domain.PurchaseOrderStatus;
import com.restoos.erp.purchasing.domain.StockAdjustment;
import com.restoos.erp.purchasing.domain.Vendor;
import com.restoos.erp.purchasing.domain.WastageLog;
import com.restoos.erp.purchasing.domain.WastageReason;
import com.restoos.erp.purchasing.repository.GoodsReceiptRepository;
import com.restoos.erp.purchasing.repository.PurchaseOrderRepository;
import com.restoos.erp.purchasing.repository.StockAdjustmentRepository;
import com.restoos.erp.purchasing.repository.VendorRepository;
import com.restoos.erp.purchasing.repository.WastageLogRepository;
import com.restoos.shared.contract.InventoryContract;
import com.restoos.shared.domain.DomainException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Phase 3 ERP Purchasing, Vendors, Goods Receiving, Wastage & Stock Adjustment service (FR-034, FR-035).
 */
@Service
public class PurchasingService {

    private final VendorRepository vendorRepository;
    private final PurchaseOrderRepository purchaseOrderRepository;
    private final GoodsReceiptRepository goodsReceiptRepository;
    private final WastageLogRepository wastageLogRepository;
    private final StockAdjustmentRepository stockAdjustmentRepository;
    private final InventoryContract inventoryContract;
    private final AuditService auditService;

    public PurchasingService(
            VendorRepository vendorRepository,
            PurchaseOrderRepository purchaseOrderRepository,
            GoodsReceiptRepository goodsReceiptRepository,
            WastageLogRepository wastageLogRepository,
            StockAdjustmentRepository stockAdjustmentRepository,
            InventoryContract inventoryContract,
            AuditService auditService
    ) {
        this.vendorRepository = vendorRepository;
        this.purchaseOrderRepository = purchaseOrderRepository;
        this.goodsReceiptRepository = goodsReceiptRepository;
        this.wastageLogRepository = wastageLogRepository;
        this.stockAdjustmentRepository = stockAdjustmentRepository;
        this.inventoryContract = inventoryContract;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<Vendor> listVendors() {
        return vendorRepository.findAllByOrderByNameAsc();
    }

    @Transactional(readOnly = true)
    public List<Vendor> listActiveVendors() {
        return vendorRepository.findByActiveTrueOrderByNameAsc();
    }

    @Transactional(readOnly = true)
    public List<PurchaseOrder> listPurchaseOrders() {
        return purchaseOrderRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional(readOnly = true)
    public PurchaseOrder getPurchaseOrder(Long poId) {
        return purchaseOrderRepository.findWithLinesById(poId)
                .orElseThrow(() -> DomainException.notFound("PO_NOT_FOUND", "Purchase order not found: " + poId));
    }

    @Transactional(readOnly = true)
    public List<GoodsReceipt> listGoodsReceipts() {
        return goodsReceiptRepository.findAllByOrderByReceivedAtDesc();
    }

    @Transactional(readOnly = true)
    public List<WastageLog> listWastageLogs() {
        return wastageLogRepository.findAllByOrderByOccurredAtDesc();
    }

    @Transactional(readOnly = true)
    public List<StockAdjustment> listStockAdjustments() {
        return stockAdjustmentRepository.findAllByOrderByOccurredAtDesc();
    }

    @Transactional(readOnly = true)
    public List<InventoryContract.InventoryItemView> listInventoryItems() {
        return inventoryContract.listActiveItems();
    }

    @Transactional
    public Vendor createVendor(
            String name,
            String contactPerson,
            String phone,
            String email,
            String gstNumber,
            String address,
            String paymentTerms,
            Long staffId
    ) {
        if (name != null && vendorRepository.existsByNameIgnoreCase(name.trim())) {
            throw DomainException.conflict("VENDOR_DUPLICATE_NAME", "Vendor '" + name.trim() + "' already exists.");
        }
        Vendor vendor = Vendor.create(name, contactPerson, phone, email, gstNumber, address, paymentTerms);
        Vendor saved;
        try {
            saved = vendorRepository.saveAndFlush(vendor);
        } catch (DataIntegrityViolationException ex) {
            throw DomainException.conflict("VENDOR_DUPLICATE_NAME", "Vendor '" + vendor.getName() + "' already exists.");
        }
        auditService.record(ActorType.STAFF, staffId, "VENDOR_CREATED", "Vendor",
                String.valueOf(saved.getId()), null,
                "{\"name\":\"" + saved.getName() + "\"}", "Created supplier vendor record");
        return saved;
    }

    @Transactional
    public Vendor updateVendor(
            Long vendorId,
            String name,
            String contactPerson,
            String phone,
            String email,
            String gstNumber,
            String address,
            String paymentTerms,
            boolean active,
            Long expectedVersion,
            Long staffId
    ) {
        Vendor vendor = vendorRepository.findById(vendorId)
                .orElseThrow(() -> DomainException.notFound("VENDOR_NOT_FOUND", "Vendor not found: " + vendorId));
        if (expectedVersion != null && !expectedVersion.equals(vendor.getVersion())) {
            throw DomainException.conflict("OPTIMISTIC_LOCK_CONFLICT", "Vendor was modified concurrently.");
        }
        String beforeName = vendor.getName();
        vendor.update(name, contactPerson, phone, email, gstNumber, address, paymentTerms, active);
        Vendor saved;
        try {
            saved = vendorRepository.saveAndFlush(vendor);
        } catch (OptimisticLockingFailureException | DataIntegrityViolationException ex) {
            throw DomainException.conflict("VENDOR_CONFLICT", "Vendor name duplicate or concurrent edit.");
        }
        auditService.record(ActorType.STAFF, staffId, "VENDOR_UPDATED", "Vendor",
                String.valueOf(saved.getId()),
                "{\"name\":\"" + beforeName + "\"}",
                "{\"name\":\"" + saved.getName() + "\",\"active\":" + saved.isActive() + "}",
                "Updated vendor record");
        return saved;
    }

    @Transactional
    public PurchaseOrder createPurchaseOrder(
            Long vendorId,
            LocalDate expectedDeliveryDate,
            String notes,
            List<CreatePoLineCommand> lineCommands,
            boolean submitImmediately,
            Long staffId
    ) {
        Vendor vendor = vendorRepository.findById(vendorId)
                .orElseThrow(() -> DomainException.notFound("VENDOR_NOT_FOUND", "Vendor not found: " + vendorId));
        if (!vendor.isActive()) {
            throw DomainException.conflict("VENDOR_INACTIVE",
                    "Cannot create purchase order for inactive vendor '" + vendor.getName() + "'.");
        }
        if (lineCommands == null || lineCommands.isEmpty()) {
            throw DomainException.badRequest("PO_EMPTY_LINES", "At least one purchase order line is required.");
        }

        String poNumber = "PO-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        PurchaseOrder po = PurchaseOrder.createDraft(poNumber, vendorId, expectedDeliveryDate, notes);
        for (CreatePoLineCommand cmd : lineCommands) {
            InventoryContract.InventoryItemView item = inventoryContract.findItem(cmd.inventoryItemId())
                    .filter(InventoryContract.InventoryItemView::active)
                    .orElseThrow(() -> DomainException.notFound("INVENTORY_ITEM_NOT_FOUND",
                            "Active inventory item not found: " + cmd.inventoryItemId()));
            po.addLine(item.id(), item.name(), item.unitSymbol(), cmd.orderedQty(), cmd.unitCost());
        }

        Instant now = Instant.now();
        if (submitImmediately) {
            po.placeOrder(staffId, now);
        }

        PurchaseOrder saved = purchaseOrderRepository.saveAndFlush(po);
        auditService.record(ActorType.STAFF, staffId,
                submitImmediately ? "PURCHASE_ORDER_ORDERED" : "PURCHASE_ORDER_DRAFTED",
                "PurchaseOrder", String.valueOf(saved.getId()),
                null,
                "{\"poNumber\":\"" + saved.getPoNumber() + "\",\"total\":" + saved.getTotalEstimatedAmount() + "}",
                "Created purchase order");
        return saved;
    }

    @Transactional
    public PurchaseOrder submitPurchaseOrder(Long poId, Long staffId, Long expectedVersion) {
        PurchaseOrder po = getPurchaseOrder(poId);
        if (expectedVersion != null && !expectedVersion.equals(po.getVersion())) {
            throw DomainException.conflict("OPTIMISTIC_LOCK_CONFLICT", "Purchase order was modified concurrently.");
        }
        PurchaseOrderStatus previous = po.getStatus();
        po.placeOrder(staffId, Instant.now());
        PurchaseOrder saved = savePoWithLockGuard(po);

        auditService.record(ActorType.STAFF, staffId, "PURCHASE_ORDER_ORDERED", "PurchaseOrder",
                String.valueOf(saved.getId()),
                "{\"status\":\"" + previous + "\"}",
                "{\"status\":\"" + saved.getStatus() + "\"}",
                "Submitted purchase order to vendor");
        return saved;
    }

    @Transactional
    public PurchaseOrder cancelPurchaseOrder(Long poId, Long staffId, String reason, Long expectedVersion) {
        PurchaseOrder po = getPurchaseOrder(poId);
        if (expectedVersion != null && !expectedVersion.equals(po.getVersion())) {
            throw DomainException.conflict("OPTIMISTIC_LOCK_CONFLICT", "Purchase order was modified concurrently.");
        }
        PurchaseOrderStatus previous = po.getStatus();
        po.cancel(staffId, reason, Instant.now());
        PurchaseOrder saved = savePoWithLockGuard(po);

        auditService.record(ActorType.STAFF, staffId, "PURCHASE_ORDER_CANCELLED", "PurchaseOrder",
                String.valueOf(saved.getId()),
                "{\"status\":\"" + previous + "\"}",
                "{\"status\":\"CANCELLED\"}",
                saved.getCancelReason());
        return saved;
    }

    @Transactional
    public GoodsReceipt receiveGoods(
            Long poId,
            String invoiceReference,
            String notes,
            List<ReceivePoLineCommand> receiptLines,
            Long staffId,
            Long expectedPoVersion
    ) {
        PurchaseOrder po = getPurchaseOrder(poId);
        if (expectedPoVersion != null && !expectedPoVersion.equals(po.getVersion())) {
            throw DomainException.conflict("OPTIMISTIC_LOCK_CONFLICT", "Purchase order was modified concurrently.");
        }
        if (receiptLines == null || receiptLines.isEmpty()) {
            throw DomainException.badRequest("NO_RECEIPT_LINES", "At least one goods receipt line is required.");
        }

        Map<Long, BigDecimal> lineQtyMap = new LinkedHashMap<>();
        Map<Long, BigDecimal> lineCostMap = new LinkedHashMap<>();
        for (ReceivePoLineCommand cmd : receiptLines) {
            if (cmd.receivedQty() == null || cmd.receivedQty().compareTo(BigDecimal.ZERO) <= 0) {
                throw DomainException.badRequest("INVALID_RECEIPT_QTY", "Received quantity must be positive.");
            }
            lineQtyMap.merge(cmd.purchaseOrderLineId(), cmd.receivedQty(), BigDecimal::add);
            if (cmd.actualUnitCost() != null) {
                lineCostMap.put(cmd.purchaseOrderLineId(), cmd.actualUnitCost());
            }
        }

        PurchaseOrderStatus previousStatus = po.getStatus();
        po.applyGoodsReceipt(lineQtyMap);
        PurchaseOrder savedPo = savePoWithLockGuard(po);

        Instant now = Instant.now();
        String grnNumber = "GRN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        GoodsReceipt grn = GoodsReceipt.create(
                grnNumber, savedPo.getId(), savedPo.getVendorId(), invoiceReference, staffId, notes, now);

        for (PurchaseOrderLine poLine : savedPo.getLines()) {
            BigDecimal qty = lineQtyMap.get(poLine.getId());
            if (qty != null) {
                BigDecimal unitCost = lineCostMap.getOrDefault(poLine.getId(), poLine.getUnitCost());
                grn.addLine(poLine, qty, unitCost);
            }
        }

        GoodsReceipt savedGrn = goodsReceiptRepository.saveAndFlush(grn);
        for (var grnLine : savedGrn.getLines()) {
            inventoryContract.recordGoodsReceipt(
                    grnLine.getInventoryItemId(),
                    grnLine.getReceivedQty(),
                    grnLine.getUnitCost(),
                    savedGrn.getId(),
                    staffId
            );
        }

        auditService.record(ActorType.STAFF, staffId, "GOODS_RECEIVED", "GoodsReceipt",
                String.valueOf(savedGrn.getId()),
                "{\"poStatus\":\"" + previousStatus + "\"}",
                "{\"grnNumber\":\"" + savedGrn.getGrnNumber() + "\",\"poStatus\":\"" + savedPo.getStatus()
                        + "\",\"totalCost\":" + savedGrn.getTotalReceivedCost() + "}",
                invoiceReference != null ? "Invoice: " + invoiceReference : "Goods receipt recorded");
        return savedGrn;
    }

    @Transactional
    public WastageLog recordWastage(
            Long inventoryItemId,
            BigDecimal quantity,
            WastageReason reasonCode,
            String notes,
            Long staffId
    ) {
        InventoryContract.InventoryItemView item = inventoryContract.findItem(inventoryItemId)
                .orElseThrow(() -> DomainException.notFound("INVENTORY_ITEM_NOT_FOUND",
                        "Inventory item not found: " + inventoryItemId));

        Instant now = Instant.now();
        WastageLog wastage = WastageLog.record(
                item.id(), item.name(), item.unitSymbol(),
                quantity, item.lastUnitCost(), reasonCode, notes, staffId, now);
        WastageLog saved = wastageLogRepository.saveAndFlush(wastage);

        inventoryContract.recordWastageDeduction(
                item.id(), saved.getQuantity(), saved.getId(), staffId, saved.getReasonCode() + ": " + saved.getNotes());

        auditService.record(ActorType.STAFF, staffId, "WASTAGE_RECORDED", "WastageLog",
                String.valueOf(saved.getId()), null,
                "{\"item\":\"" + saved.getItemNameSnapshot() + "\",\"qty\":" + saved.getQuantity()
                        + ",\"estimatedLoss\":" + saved.getEstimatedCostLoss() + "}",
                saved.getReasonCode() + " - " + saved.getNotes());
        return saved;
    }

    @Transactional
    public StockAdjustment recordStockAdjustment(
            Long inventoryItemId,
            AdjustmentType adjustmentType,
            BigDecimal quantityDelta,
            String reason,
            Long staffId
    ) {
        InventoryContract.InventoryItemView item = inventoryContract.findItem(inventoryItemId)
                .orElseThrow(() -> DomainException.notFound("INVENTORY_ITEM_NOT_FOUND",
                        "Inventory item not found: " + inventoryItemId));

        Instant now = Instant.now();
        StockAdjustment adjustment = StockAdjustment.record(
                item.id(), item.name(), item.unitSymbol(),
                quantityDelta, item.lastUnitCost(), adjustmentType, reason, staffId, now);
        StockAdjustment saved = stockAdjustmentRepository.saveAndFlush(adjustment);

        inventoryContract.recordStockAdjustment(
                item.id(), saved.getQuantityDelta(), saved.getId(), staffId,
                saved.getAdjustmentType() + ": " + saved.getReason());

        auditService.record(ActorType.STAFF, staffId, "STOCK_ADJUSTED", "StockAdjustment",
                String.valueOf(saved.getId()), null,
                "{\"item\":\"" + saved.getItemNameSnapshot() + "\",\"delta\":" + saved.getQuantityDelta()
                        + ",\"type\":\"" + saved.getAdjustmentType() + "\"}",
                saved.getReason());
        return saved;
    }

    private PurchaseOrder savePoWithLockGuard(PurchaseOrder po) {
        try {
            return purchaseOrderRepository.saveAndFlush(po);
        } catch (OptimisticLockingFailureException ex) {
            throw DomainException.conflict("OPTIMISTIC_LOCK_CONFLICT",
                    "Purchase order " + po.getPoNumber() + " was modified concurrently.");
        }
    }

    public record CreatePoLineCommand(Long inventoryItemId, BigDecimal orderedQty, BigDecimal unitCost) {
    }

    public record ReceivePoLineCommand(Long purchaseOrderLineId, BigDecimal receivedQty, BigDecimal actualUnitCost) {
    }
}
