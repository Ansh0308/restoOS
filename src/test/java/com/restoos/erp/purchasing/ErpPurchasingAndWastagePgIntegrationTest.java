package com.restoos.erp.purchasing;

import com.restoos.audit.AuditQueryService;
import com.restoos.dining.service.TableSessionService;
import com.restoos.erp.inventory.domain.InventoryItem;
import com.restoos.erp.inventory.service.InventoryContractAdapter;
import com.restoos.erp.inventory.service.InventoryService;
import com.restoos.erp.purchasing.domain.AdjustmentType;
import com.restoos.erp.purchasing.domain.GoodsReceipt;
import com.restoos.erp.purchasing.domain.PurchaseOrder;
import com.restoos.erp.purchasing.domain.PurchaseOrderStatus;
import com.restoos.erp.purchasing.domain.StockAdjustment;
import com.restoos.erp.purchasing.domain.Vendor;
import com.restoos.erp.purchasing.domain.WastageLog;
import com.restoos.erp.purchasing.domain.WastageReason;
import com.restoos.erp.purchasing.service.PurchasingAnalyticsService;
import com.restoos.erp.purchasing.service.PurchasingService;
import com.restoos.menu.domain.DietaryTag;
import com.restoos.menu.domain.MenuCategory;
import com.restoos.menu.domain.MenuItem;
import com.restoos.menu.service.MenuManagementService;
import com.restoos.ordering.service.CartService;
import com.restoos.ordering.service.OrderPlacementService;
import com.restoos.shared.contract.InventoryContract;
import com.restoos.shared.domain.DomainException;
import com.restoos.tablemanagement.domain.DiningArea;
import com.restoos.tablemanagement.domain.DiningTable;
import com.restoos.tablemanagement.service.TableManagementService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * TST-INV-003 & TST-INV-004 PostgreSQL 16 integration suite:
 * verifies Flyway V11, Vendor uniqueness, PO -> GRN stock receiving & over-receipt protection,
 * Wastage & StockAdjustment ledger updates, Estimated Food Cost RPT-15 reconciliation, and AuditEvents.
 */
@SpringBootTest
@Testcontainers
@ActiveProfiles("test")
class ErpPurchasingAndWastagePgIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private PurchasingService purchasingService;

    @Autowired
    private PurchasingAnalyticsService analyticsService;

    @Autowired
    private InventoryContract inventoryContract;

    @Autowired
    private InventoryService inventoryService;

    @Autowired
    private TableManagementService tableManagementService;

    @Autowired
    private MenuManagementService menuManagementService;

    @Autowired
    private TableSessionService tableSessionService;

    @Autowired
    private CartService cartService;

    @Autowired
    private OrderPlacementService orderPlacementService;

    @Autowired
    private AuditQueryService auditQueryService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void tstInv003And004PurchasingReceivingWastageAndEstimatedFoodCostAgainstPostgres16() {
        Integer v11Count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM flyway_schema_history WHERE version = '11' AND success = TRUE",
                Integer.class
        );
        assertThat(v11Count).isEqualTo(1);
        assertThat(inventoryContract).isInstanceOf(InventoryContractAdapter.class);

        String suffix = String.valueOf(System.nanoTime());
        InventoryItem paneerItem = inventoryService.createItem(
                "PUR-PNR-" + suffix, "Fresh Paneer Block", "KG",
                new BigDecimal("18.000"), new BigDecimal("5.000"), new BigDecimal("320.00"), 1L);
        InventoryItem riceItem = inventoryService.createItem(
                "PUR-RICE-" + suffix, "Aged Basmati Rice", "KG",
                new BigDecimal("40.000"), new BigDecimal("10.000"), new BigDecimal("115.00"), 1L);
        Long paneerId = paneerItem.getId();
        Long riceId = riceItem.getId();

        // Baseline stock of Paneer = 18.000 kg
        BigDecimal initialQty = inventoryContract.findItem(paneerId).orElseThrow().currentQty();

        // 1. TST-INV-003: Vendor creation + duplicate vendor name guard (409)
        Vendor dairy = purchasingService.createVendor(
                "Anand Fresh Dairy-" + suffix,
                "Suresh Patel", "9825012345", "orders@ananddairy.example", "24ABCDE1234F1Z2",
                "GIDC Phase 2", "Net 15", 1L
        );
        assertThatThrownBy(() -> purchasingService.createVendor(
                dairy.getName(), null, null, null, null, null, null, 1L))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).getStatus()).isEqualTo(HttpStatus.CONFLICT));

        // 2. Create Draft PO, submit -> ORDERED, partial receive -> PARTIALLY_RECEIVED, final receive -> RECEIVED
        PurchaseOrder draft = purchasingService.createPurchaseOrder(
                dairy.getId(),
                LocalDate.now().plusDays(1),
                "Morning paneer & rice replenishment",
                List.of(
                        new PurchasingService.CreatePoLineCommand(paneerId, new BigDecimal("10.000"), new BigDecimal("330.00")),
                        new PurchasingService.CreatePoLineCommand(riceId, new BigDecimal("20.000"), new BigDecimal("120.00"))
                ),
                false,
                1L
        );
        assertThat(draft.getStatus()).isEqualTo(PurchaseOrderStatus.DRAFT);
        assertThat(draft.getTotalEstimatedAmount()).isEqualByComparingTo("5700.00");

        PurchaseOrder ordered = purchasingService.submitPurchaseOrder(draft.getId(), 1L, draft.getVersion());
        assertThat(ordered.getStatus()).isEqualTo(PurchaseOrderStatus.ORDERED);

        Long paneerLineId = ordered.getLines().stream()
                .filter(l -> l.getInventoryItemId().equals(paneerId)).findFirst().orElseThrow().getId();
        Long riceLineId = ordered.getLines().stream()
                .filter(l -> l.getInventoryItemId().equals(riceId)).findFirst().orElseThrow().getId();

        // Partial receipt: 6 kg paneer @ 330.00 = 1980.00
        GoodsReceipt grn1 = purchasingService.receiveGoods(
                ordered.getId(),
                "INV-DAIRY-101",
                "Morning partial delivery",
                List.of(new PurchasingService.ReceivePoLineCommand(paneerLineId, new BigDecimal("6.000"), new BigDecimal("330.00"))),
                1L,
                ordered.getVersion()
        );
        assertThat(grn1.getTotalReceivedCost()).isEqualByComparingTo("1980.00");
        assertThat(purchasingService.getPurchaseOrder(ordered.getId()).getStatus())
                .isEqualTo(PurchaseOrderStatus.PARTIALLY_RECEIVED);
        assertThat(inventoryContract.findItem(paneerId).orElseThrow().currentQty())
                .isEqualByComparingTo(initialQty.add(new BigDecimal("6.000")));

        // Over-receipt attempt (5 kg when 4 kg remain) -> 409 Conflict
        assertThatThrownBy(() -> purchasingService.receiveGoods(
                ordered.getId(), "INV-BAD", null,
                List.of(new PurchasingService.ReceivePoLineCommand(paneerLineId, new BigDecimal("5.000"), null)),
                1L, null))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).getStatus()).isEqualTo(HttpStatus.CONFLICT));

        // Receive remaining 4 kg paneer + 20 kg rice -> PO becomes RECEIVED (total 3720.00)
        GoodsReceipt grn2 = purchasingService.receiveGoods(
                ordered.getId(),
                "INV-DAIRY-102",
                "Afternoon balance delivery",
                List.of(
                        new PurchasingService.ReceivePoLineCommand(paneerLineId, new BigDecimal("4.000"), new BigDecimal("330.00")),
                        new PurchasingService.ReceivePoLineCommand(riceLineId, new BigDecimal("20.000"), new BigDecimal("120.00"))
                ),
                1L,
                null
        );
        assertThat(grn2.getTotalReceivedCost()).isEqualByComparingTo("3720.00");
        assertThat(purchasingService.getPurchaseOrder(ordered.getId()).getStatus())
                .isEqualTo(PurchaseOrderStatus.RECEIVED);
        assertThat(inventoryContract.findItem(paneerId).orElseThrow().currentQty())
                .isEqualByComparingTo(initialQty.add(new BigDecimal("10.000")));

        // 3. TST-INV-004: Record Wastage & Stock Adjustment + Estimated Food Cost RPT-15 reconciliation
        WastageLog wastage = purchasingService.recordWastage(
                paneerId, new BigDecimal("1.000"), WastageReason.SPOILAGE, "Chiller door left ajar", 1L);
        assertThat(wastage.getEstimatedCostLoss()).isEqualByComparingTo("330.00");

        // Wastage exceeding current stock -> 409 INSUFFICIENT_STOCK
        assertThatThrownBy(() -> purchasingService.recordWastage(
                paneerId, new BigDecimal("999.000"), WastageReason.SPOILAGE, "Too much", 1L))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).getErrorCode()).isEqualTo("INSUFFICIENT_STOCK"));

        StockAdjustment shrinkage = purchasingService.recordStockAdjustment(
                riceId, AdjustmentType.AUDIT_SHRINKAGE, new BigDecimal("-1.000"), "Evening physical count variance", 1L);
        assertThat(shrinkage.getEstimatedCostImpact()).isEqualByComparingTo("-120.00");

        // Place a valid customer order (INR 10000.00) so Estimated Food Cost % is calculated deterministically
        DiningArea area = tableManagementService.createArea("ERP Hall-" + System.nanoTime(), 1, 1L);
        DiningTable table = tableManagementService.createTable("T-ERP-1", 4, area.getId(), 1L);
        MenuCategory cat = menuManagementService.createCategory("ERP Mains-" + System.nanoTime(), 1, 1L);
        MenuItem platter = menuManagementService.createItem(new MenuManagementService.SaveMenuItemCommand(
                cat.getId(), "Royal Feast Platter", "Chef special",
                new BigDecimal("2500.00"), DietaryTag.VEG, null, true), null, 1L);
        var opened = tableSessionService.openSession(table.getId(), table.getTableCode(), 1L);
        var joined = tableSessionService.joinTable(table.getId(), opened.rawJoinCode());
        cartService.addItem(opened.session().getId(), platter.getId(), 4, null);
        orderPlacementService.placeOrderFromCart(opened.session().getId(), joined.customerSession().getId(), "erp-order-1", null);

        LocalDate todayIst = LocalDate.now(ZoneId.of("Asia/Kolkata"));
        PurchasingAnalyticsService.EstimatedFoodCostReport report =
                analyticsService.getEstimatedFoodCostReport(todayIst.minusDays(1), todayIst);

        assertThat(report.estimated()).isTrue();
        assertThat(report.methodologyLabel()).contains("ESTIMATED");
        // Purchases: 1980 + 3720 = 5700.00; Wastage: 330.00; Shrinkage: 120.00 -> Est total cost: 6150.00
        assertThat(report.totalPurchasesCost()).isEqualByComparingTo("5700.00");
        assertThat(report.estimatedWastageLoss()).isEqualByComparingTo("330.00");
        assertThat(report.estimatedShrinkageLoss()).isEqualByComparingTo("120.00");
        assertThat(report.estimatedTotalCost()).isEqualByComparingTo("6150.00");
        assertThat(report.validFoodSalesRevenue()).isEqualByComparingTo("10000.00");
        assertThat(report.estimatedFoodCostPercent()).isEqualByComparingTo("61.50");
        assertThat(report.estimatedContributionMargin()).isEqualByComparingTo("3850.00");

        // Audit trail check
        assertThat(auditQueryService.search("GoodsReceipt", "GOODS_RECEIVED", null, 0, 10).events()).isNotEmpty();
        assertThat(auditQueryService.search("WastageLog", "WASTAGE_RECORDED", null, 0, 10).events()).isNotEmpty();
        assertThat(auditQueryService.search("StockAdjustment", "STOCK_ADJUSTED", null, 0, 10).events()).isNotEmpty();
    }
}
