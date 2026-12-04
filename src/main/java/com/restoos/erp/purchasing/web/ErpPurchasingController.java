package com.restoos.erp.purchasing.web;

import com.restoos.erp.purchasing.domain.AdjustmentType;
import com.restoos.erp.purchasing.domain.GoodsReceipt;
import com.restoos.erp.purchasing.domain.PurchaseOrder;
import com.restoos.erp.purchasing.domain.StockAdjustment;
import com.restoos.erp.purchasing.domain.Vendor;
import com.restoos.erp.purchasing.domain.WastageLog;
import com.restoos.erp.purchasing.domain.WastageReason;
import com.restoos.erp.purchasing.service.PurchasingAnalyticsService;
import com.restoos.erp.purchasing.service.PurchasingService;
import com.restoos.identity.service.StaffPrincipal;
import com.restoos.shared.domain.DomainException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Phase 3 ERP Purchasing, Vendors, Goods Receiving, Wastage, Adjustments & Estimated Food Cost controller (FR-034, FR-035).
 */
@Controller
@PreAuthorize("hasAnyRole('OWNER', 'MANAGER')")
public class ErpPurchasingController {

    private final PurchasingService purchasingService;
    private final PurchasingAnalyticsService analyticsService;

    public ErpPurchasingController(
            PurchasingService purchasingService,
            PurchasingAnalyticsService analyticsService
    ) {
        this.purchasingService = purchasingService;
        this.analyticsService = analyticsService;
    }

    @GetMapping("/admin/erp/purchasing")
    public String purchasingDashboard(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            Model model,
            @AuthenticationPrincipal StaffPrincipal principal
    ) {
        List<Vendor> vendors = purchasingService.listVendors();
        Map<Long, String> vendorNames = vendors.stream()
                .collect(Collectors.toMap(Vendor::getId, Vendor::getName, (a, b) -> a));

        model.addAttribute("vendors", vendors);
        model.addAttribute("activeVendors", purchasingService.listActiveVendors());
        model.addAttribute("vendorNames", vendorNames);
        model.addAttribute("purchaseOrders", purchasingService.listPurchaseOrders());
        model.addAttribute("goodsReceipts", purchasingService.listGoodsReceipts());
        model.addAttribute("wastageLogs", purchasingService.listWastageLogs());
        model.addAttribute("stockAdjustments", purchasingService.listStockAdjustments());
        model.addAttribute("inventoryItems", purchasingService.listInventoryItems());
        model.addAttribute("wastageReasons", WastageReason.values());
        model.addAttribute("adjustmentTypes", AdjustmentType.values());
        model.addAttribute("foodCostReport", analyticsService.getEstimatedFoodCostReport(fromDate, toDate));
        model.addAttribute("staffName", principal != null ? principal.getFullName() : "Manager");
        model.addAttribute("roleLabel", principal != null ? principal.getRole().getDisplayName() : "Operations");
        return "erp/purchasing/dashboard";
    }

    @PostMapping("/admin/erp/purchasing/vendors")
    public String createVendorForm(
            @RequestParam String name,
            @RequestParam(required = false) String contactPerson,
            @RequestParam(required = false) String phone,
            @RequestParam(required = false) String email,
            @RequestParam(required = false) String gstNumber,
            @RequestParam(required = false) String paymentTerms,
            @AuthenticationPrincipal StaffPrincipal principal,
            RedirectAttributes redirectAttributes
    ) {
        try {
            Vendor created = purchasingService.createVendor(
                    name, contactPerson, phone, email, gstNumber, null, paymentTerms, resolveStaffId(principal));
            redirectAttributes.addFlashAttribute("successMessage", "Added vendor: " + created.getName());
        } catch (DomainException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/erp/purchasing";
    }

    @PostMapping("/admin/erp/purchasing/wastage")
    public String recordWastageForm(
            @RequestParam Long inventoryItemId,
            @RequestParam BigDecimal quantity,
            @RequestParam WastageReason reasonCode,
            @RequestParam String notes,
            @AuthenticationPrincipal StaffPrincipal principal,
            RedirectAttributes redirectAttributes
    ) {
        try {
            WastageLog log = purchasingService.recordWastage(
                    inventoryItemId, quantity, reasonCode, notes, resolveStaffId(principal));
            redirectAttributes.addFlashAttribute("successMessage",
                    "Recorded wastage for " + log.getItemNameSnapshot() + " (Est. loss: INR " + log.getEstimatedCostLoss() + ")");
        } catch (DomainException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/erp/purchasing";
    }

    @PostMapping("/admin/erp/purchasing/adjustments")
    public String recordAdjustmentForm(
            @RequestParam Long inventoryItemId,
            @RequestParam AdjustmentType adjustmentType,
            @RequestParam BigDecimal quantityDelta,
            @RequestParam String reason,
            @AuthenticationPrincipal StaffPrincipal principal,
            RedirectAttributes redirectAttributes
    ) {
        try {
            StockAdjustment adj = purchasingService.recordStockAdjustment(
                    inventoryItemId, adjustmentType, quantityDelta, reason, resolveStaffId(principal));
            redirectAttributes.addFlashAttribute("successMessage",
                    "Recorded stock adjustment (" + adj.getAdjustmentType() + ") for " + adj.getItemNameSnapshot());
        } catch (DomainException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/erp/purchasing";
    }

    // ---- REST APIs (/api/admin/erp/purchasing/**) ----

    @PostMapping("/api/admin/erp/purchasing/vendors")
    @ResponseBody
    public ResponseEntity<VendorResponse> createVendorApi(
            @Valid @RequestBody CreateVendorRequest request,
            @AuthenticationPrincipal StaffPrincipal principal
    ) {
        Vendor created = purchasingService.createVendor(
                request.name(), request.contactPerson(), request.phone(),
                request.email(), request.gstNumber(), request.address(),
                request.paymentTerms(), resolveStaffId(principal));
        return ResponseEntity.status(HttpStatus.CREATED).body(VendorResponse.from(created));
    }

    @PutMapping("/api/admin/erp/purchasing/vendors/{vendorId}")
    @ResponseBody
    public ResponseEntity<VendorResponse> updateVendorApi(
            @PathVariable Long vendorId,
            @Valid @RequestBody UpdateVendorRequest request,
            @AuthenticationPrincipal StaffPrincipal principal
    ) {
        Vendor updated = purchasingService.updateVendor(
                vendorId, request.name(), request.contactPerson(), request.phone(),
                request.email(), request.gstNumber(), request.address(),
                request.paymentTerms(), request.active(), request.expectedVersion(), resolveStaffId(principal));
        return ResponseEntity.ok(VendorResponse.from(updated));
    }

    @PostMapping("/api/admin/erp/purchasing/orders")
    @ResponseBody
    public ResponseEntity<PurchaseOrderResponse> createPoApi(
            @Valid @RequestBody CreatePoRequest request,
            @AuthenticationPrincipal StaffPrincipal principal
    ) {
        List<PurchasingService.CreatePoLineCommand> lines = request.lines().stream()
                .map(l -> new PurchasingService.CreatePoLineCommand(l.inventoryItemId(), l.orderedQty(), l.unitCost()))
                .toList();
        PurchaseOrder created = purchasingService.createPurchaseOrder(
                request.vendorId(),
                request.expectedDeliveryDate(),
                request.notes(),
                lines,
                request.submitImmediately(),
                resolveStaffId(principal)
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(PurchaseOrderResponse.from(created));
    }

    @PostMapping("/api/admin/erp/purchasing/orders/{poId}/submit")
    @ResponseBody
    public ResponseEntity<PurchaseOrderResponse> submitPoApi(
            @PathVariable Long poId,
            @RequestBody(required = false) VersionRequest request,
            @AuthenticationPrincipal StaffPrincipal principal
    ) {
        PurchaseOrder updated = purchasingService.submitPurchaseOrder(
                poId, resolveStaffId(principal), request != null ? request.expectedVersion() : null);
        return ResponseEntity.ok(PurchaseOrderResponse.from(updated));
    }

    @PostMapping("/api/admin/erp/purchasing/orders/{poId}/cancel")
    @ResponseBody
    public ResponseEntity<PurchaseOrderResponse> cancelPoApi(
            @PathVariable Long poId,
            @Valid @RequestBody CancelPoRequest request,
            @AuthenticationPrincipal StaffPrincipal principal
    ) {
        PurchaseOrder updated = purchasingService.cancelPurchaseOrder(
                poId, resolveStaffId(principal), request.reason(), request.expectedVersion());
        return ResponseEntity.ok(PurchaseOrderResponse.from(updated));
    }

    @PostMapping("/api/admin/erp/purchasing/orders/{poId}/receive")
    @ResponseBody
    public ResponseEntity<GoodsReceiptResponse> receiveGoodsApi(
            @PathVariable Long poId,
            @Valid @RequestBody ReceiveGoodsRequest request,
            @AuthenticationPrincipal StaffPrincipal principal
    ) {
        List<PurchasingService.ReceivePoLineCommand> lines = request.lines().stream()
                .map(l -> new PurchasingService.ReceivePoLineCommand(
                        l.purchaseOrderLineId(), l.receivedQty(), l.actualUnitCost()))
                .toList();
        GoodsReceipt grn = purchasingService.receiveGoods(
                poId,
                request.invoiceReference(),
                request.notes(),
                lines,
                resolveStaffId(principal),
                request.expectedPoVersion()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(GoodsReceiptResponse.from(grn));
    }

    @PostMapping("/api/admin/erp/purchasing/wastage")
    @ResponseBody
    public ResponseEntity<WastageResponse> recordWastageApi(
            @Valid @RequestBody RecordWastageRequest request,
            @AuthenticationPrincipal StaffPrincipal principal
    ) {
        WastageLog saved = purchasingService.recordWastage(
                request.inventoryItemId(), request.quantity(), request.reasonCode(),
                request.notes(), resolveStaffId(principal));
        return ResponseEntity.status(HttpStatus.CREATED).body(WastageResponse.from(saved));
    }

    @PostMapping("/api/admin/erp/purchasing/adjustments")
    @ResponseBody
    public ResponseEntity<AdjustmentResponse> recordAdjustmentApi(
            @Valid @RequestBody RecordAdjustmentRequest request,
            @AuthenticationPrincipal StaffPrincipal principal
    ) {
        StockAdjustment saved = purchasingService.recordStockAdjustment(
                request.inventoryItemId(), request.adjustmentType(), request.quantityDelta(),
                request.reason(), resolveStaffId(principal));
        return ResponseEntity.status(HttpStatus.CREATED).body(AdjustmentResponse.from(saved));
    }

    @GetMapping("/api/admin/erp/purchasing/reports/estimated-food-cost")
    @ResponseBody
    public ResponseEntity<PurchasingAnalyticsService.EstimatedFoodCostReport> estimatedFoodCostApi(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate
    ) {
        return ResponseEntity.ok(analyticsService.getEstimatedFoodCostReport(fromDate, toDate));
    }

    private Long resolveStaffId(StaffPrincipal principal) {
        return principal != null && principal.getStaffId() != null ? principal.getStaffId() : 1L;
    }

    public record CreateVendorRequest(
            @NotBlank @Size(max = 120) String name,
            @Size(max = 120) String contactPerson,
            @Size(max = 32) String phone,
            @Size(max = 120) String email,
            @Size(max = 32) String gstNumber,
            @Size(max = 255) String address,
            @Size(max = 120) String paymentTerms
    ) {
    }

    public record UpdateVendorRequest(
            @NotBlank @Size(max = 120) String name,
            @Size(max = 120) String contactPerson,
            @Size(max = 32) String phone,
            @Size(max = 120) String email,
            @Size(max = 32) String gstNumber,
            @Size(max = 255) String address,
            @Size(max = 120) String paymentTerms,
            boolean active,
            Long expectedVersion
    ) {
    }

    public record CreatePoLineRequest(
            @NotNull Long inventoryItemId,
            @NotNull @DecimalMin("0.001") BigDecimal orderedQty,
            @NotNull @DecimalMin("0.00") BigDecimal unitCost
    ) {
    }

    public record CreatePoRequest(
            @NotNull Long vendorId,
            LocalDate expectedDeliveryDate,
            @Size(max = 500) String notes,
            @NotEmpty @Valid List<CreatePoLineRequest> lines,
            boolean submitImmediately
    ) {
    }

    public record VersionRequest(Long expectedVersion) {
    }

    public record CancelPoRequest(
            @NotBlank @Size(max = 255) String reason,
            Long expectedVersion
    ) {
    }

    public record ReceiveLineRequest(
            @NotNull Long purchaseOrderLineId,
            @NotNull @DecimalMin("0.001") BigDecimal receivedQty,
            @DecimalMin("0.00") BigDecimal actualUnitCost
    ) {
    }

    public record ReceiveGoodsRequest(
            @Size(max = 80) String invoiceReference,
            @Size(max = 500) String notes,
            @NotEmpty @Valid List<ReceiveLineRequest> lines,
            Long expectedPoVersion
    ) {
    }

    public record RecordWastageRequest(
            @NotNull Long inventoryItemId,
            @NotNull @DecimalMin("0.001") BigDecimal quantity,
            @NotNull WastageReason reasonCode,
            @NotBlank @Size(max = 500) String notes
    ) {
    }

    public record RecordAdjustmentRequest(
            @NotNull Long inventoryItemId,
            @NotNull AdjustmentType adjustmentType,
            @NotNull BigDecimal quantityDelta,
            @NotBlank @Size(max = 500) String reason
    ) {
    }

    public record VendorResponse(Long id, String name, boolean active, Long version) {
        static VendorResponse from(Vendor v) {
            return new VendorResponse(v.getId(), v.getName(), v.isActive(), v.getVersion());
        }
    }

    public record PoLineResponse(Long id, Long inventoryItemId, String itemName, BigDecimal orderedQty,
                                 BigDecimal receivedQty, BigDecimal unitCost, BigDecimal lineTotal) {
    }

    public record PurchaseOrderResponse(Long id, String poNumber, Long vendorId, String status,
                                        BigDecimal totalEstimatedAmount, Long version, List<PoLineResponse> lines) {
        static PurchaseOrderResponse from(PurchaseOrder po) {
            List<PoLineResponse> lineDtos = po.getLines().stream()
                    .map(l -> new PoLineResponse(l.getId(), l.getInventoryItemId(), l.getItemNameSnapshot(),
                            l.getOrderedQty(), l.getReceivedQty(), l.getUnitCost(), l.getLineTotal()))
                    .toList();
            return new PurchaseOrderResponse(po.getId(), po.getPoNumber(), po.getVendorId(),
                    po.getStatus().name(), po.getTotalEstimatedAmount(), po.getVersion(), lineDtos);
        }
    }

    public record GoodsReceiptResponse(Long id, String grnNumber, Long purchaseOrderId,
                                       BigDecimal totalReceivedCost, int lineCount) {
        static GoodsReceiptResponse from(GoodsReceipt grn) {
            return new GoodsReceiptResponse(grn.getId(), grn.getGrnNumber(), grn.getPurchaseOrderId(),
                    grn.getTotalReceivedCost(), grn.getLines().size());
        }
    }

    public record WastageResponse(Long id, Long inventoryItemId, String itemName, BigDecimal quantity,
                                  BigDecimal estimatedCostLoss, String reasonCode) {
        static WastageResponse from(WastageLog log) {
            return new WastageResponse(log.getId(), log.getInventoryItemId(), log.getItemNameSnapshot(),
                    log.getQuantity(), log.getEstimatedCostLoss(), log.getReasonCode().name());
        }
    }

    public record AdjustmentResponse(Long id, Long inventoryItemId, String itemName,
                                     BigDecimal quantityDelta, String adjustmentType) {
        static AdjustmentResponse from(StockAdjustment adj) {
            return new AdjustmentResponse(adj.getId(), adj.getInventoryItemId(), adj.getItemNameSnapshot(),
                    adj.getQuantityDelta(), adj.getAdjustmentType().name());
        }
    }
}
