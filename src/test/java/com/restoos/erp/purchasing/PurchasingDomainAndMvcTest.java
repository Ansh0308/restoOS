package com.restoos.erp.purchasing;

import com.restoos.configuration.SecurityConfig;
import com.restoos.erp.purchasing.domain.AdjustmentType;
import com.restoos.erp.purchasing.domain.PurchaseOrder;
import com.restoos.erp.purchasing.domain.PurchaseOrderStatus;
import com.restoos.erp.purchasing.domain.StockAdjustment;
import com.restoos.erp.purchasing.domain.Vendor;
import com.restoos.erp.purchasing.domain.WastageLog;
import com.restoos.erp.purchasing.domain.WastageReason;
import com.restoos.erp.purchasing.service.PurchasingAnalyticsService;
import com.restoos.erp.purchasing.service.PurchasingService;
import com.restoos.erp.purchasing.web.ErpPurchasingController;
import com.restoos.shared.contract.InventoryContract;
import com.restoos.shared.domain.DomainException;
import com.restoos.shared.web.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * TST-INV-003 & TST-INV-004 domain unit invariants, Estimated Food Cost label check, and WebMvc RBAC test.
 */
@WebMvcTest(controllers = ErpPurchasingController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
@ActiveProfiles("test")
class PurchasingDomainAndMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PurchasingService purchasingService;

    @MockitoBean
    private PurchasingAnalyticsService analyticsService;

    @Test
    void enforcesPoOverReceiptCancellationAndAdjustmentDirectionInvariants() {
        PurchaseOrder po = PurchaseOrder.createDraft("PO-TEST-01", 10L, LocalDate.now().plusDays(1), "Weekly dairy");
        var line = po.addLine(1L, "Fresh Paneer", "kg", new BigDecimal("10.000"), new BigDecimal("320.00"));
        ReflectionTestUtils.setField(line, "id", 101L);
        assertThat(po.getTotalEstimatedAmount()).isEqualByComparingTo("3200.00");

        // Cannot receive before ORDERED
        assertThatThrownBy(() -> po.applyGoodsReceipt(Map.of(101L, new BigDecimal("2.000"))))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).getErrorCode()).isEqualTo("PO_NOT_RECEIVABLE"));

        po.placeOrder(1L, Instant.now());
        assertThat(po.getStatus()).isEqualTo(PurchaseOrderStatus.ORDERED);

        // Partial receipt 4/10 -> PARTIALLY_RECEIVED
        po.applyGoodsReceipt(Map.of(101L, new BigDecimal("4.000")));
        assertThat(po.getStatus()).isEqualTo(PurchaseOrderStatus.PARTIALLY_RECEIVED);

        // Over-receipt 7/6 remaining -> 409 OVER_RECEIPT_NOT_ALLOWED
        assertThatThrownBy(() -> po.applyGoodsReceipt(Map.of(101L, new BigDecimal("7.000"))))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).getErrorCode()).isEqualTo("OVER_RECEIPT_NOT_ALLOWED"));

        // Cannot cancel once partially received
        assertThatThrownBy(() -> po.cancel(1L, "No longer needed", Instant.now()))
                .isInstanceOf(DomainException.class);

        // Remaining 6 -> RECEIVED
        po.applyGoodsReceipt(Map.of(101L, new BigDecimal("6.000")));
        assertThat(po.getStatus()).isEqualTo(PurchaseOrderStatus.RECEIVED);

        // Adjustment direction invariant & Wastage BigDecimal calculation
        assertThatThrownBy(() -> StockAdjustment.record(
                1L, "Fresh Paneer", "kg", new BigDecimal("-1.000"), new BigDecimal("320.00"),
                AdjustmentType.AUDIT_SURPLUS, "Wrong sign", 1L, Instant.now()))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).getErrorCode()).isEqualTo("ADJUSTMENT_DIRECTION_MISMATCH"));

        WastageLog wastage = WastageLog.record(
                1L, "Fresh Paneer", "kg", new BigDecimal("1.500"), new BigDecimal("320.00"),
                WastageReason.SPOILAGE, "Power outage in chiller", 1L, Instant.now());
        assertThat(wastage.getEstimatedCostLoss()).isEqualByComparingTo("480.00");
    }

    @Test
    @WithMockUser(username = "waiter", roles = "WAITER")
    void forbidsNonManagerRolesFromErpPurchasing() throws Exception {
        mockMvc.perform(get("/admin/erp/purchasing")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/erp/purchasing/reports/estimated-food-cost")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "owner", roles = "OWNER")
    void rendersErpPurchasingDashboardAndEstimatedFoodCostReportForOwner() throws Exception {
        Vendor v = Vendor.create("Metro Dairy", "Ramesh", "9876543210", null, "27ABCDE1234F1Z5", null, "Net 15");
        ReflectionTestUtils.setField(v, "id", 5L);

        when(purchasingService.listVendors()).thenReturn(List.of(v));
        when(purchasingService.listActiveVendors()).thenReturn(List.of(v));
        when(purchasingService.listPurchaseOrders()).thenReturn(List.of());
        when(purchasingService.listGoodsReceipts()).thenReturn(List.of());
        when(purchasingService.listWastageLogs()).thenReturn(List.of());
        when(purchasingService.listStockAdjustments()).thenReturn(List.of());
        when(purchasingService.listInventoryItems()).thenReturn(List.of(
                new InventoryContract.InventoryItemView(
                        1L, "Fresh Paneer Block", "kg", new BigDecimal("18.000"),
                        new BigDecimal("5.000"), new BigDecimal("320.00"), true)
        ));

        PurchasingAnalyticsService.EstimatedFoodCostReport report =
                new PurchasingAnalyticsService.EstimatedFoodCostReport(
                        true,
                        PurchasingAnalyticsService.METHODOLOGY_LABEL,
                        LocalDate.now().minusDays(29),
                        LocalDate.now(),
                        "Asia/Kolkata",
                        new BigDecimal("3200.00"),
                        new BigDecimal("480.00"),
                        new BigDecimal("115.00"),
                        new BigDecimal("3795.00"),
                        new BigDecimal("10000.00"),
                        new BigDecimal("37.95"),
                        new BigDecimal("6205.00"),
                        List.of(new PurchasingAnalyticsService.WastageReasonSummary(
                                "SPOILAGE", 1L, new BigDecimal("1.500"), new BigDecimal("480.00")))
                );
        when(analyticsService.getEstimatedFoodCostReport(any(), any())).thenReturn(report);

        mockMvc.perform(get("/admin/erp/purchasing"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("ESTIMATED")))
                .andExpect(content().string(containsString("37.95%")));

        mockMvc.perform(get("/api/admin/erp/purchasing/reports/estimated-food-cost"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estimated").value(true))
                .andExpect(jsonPath("$.methodologyLabel").value(containsString("ESTIMATED")))
                .andExpect(jsonPath("$.estimatedFoodCostPercent").value(37.95));
    }
}
