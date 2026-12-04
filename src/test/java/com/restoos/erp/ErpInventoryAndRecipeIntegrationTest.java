package com.restoos.erp;

import com.restoos.dining.service.TableSessionService;
import com.restoos.erp.inventory.domain.InventoryItem;
import com.restoos.erp.inventory.domain.StockMovementType;
import com.restoos.erp.inventory.service.InventoryService;
import com.restoos.erp.recipes.service.RecipeService;
import com.restoos.menu.domain.DietaryTag;
import com.restoos.menu.domain.MenuCategory;
import com.restoos.menu.domain.MenuItem;
import com.restoos.menu.service.MenuManagementService;
import com.restoos.ordering.domain.Order;
import com.restoos.ordering.service.CartService;
import com.restoos.ordering.service.OrderPlacementService;
import com.restoos.shared.domain.DomainException;
import com.restoos.tablemanagement.domain.DiningArea;
import com.restoos.tablemanagement.domain.DiningTable;
import com.restoos.tablemanagement.service.TableManagementService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * TST-INV-001 & TST-INV-002: Phase 3 ERP Inventory, Low-Stock Alerts,
 * Versioned Recipes, Atomic Stock Reservation/Consumption/Release & RBAC.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@ActiveProfiles("test")
class ErpInventoryAndRecipeIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired private InventoryService inventoryService;
    @Autowired private RecipeService recipeService;
    @Autowired private MenuManagementService menuManagementService;
    @Autowired private TableManagementService tableManagementService;
    @Autowired private TableSessionService tableSessionService;
    @Autowired private CartService cartService;
    @Autowired private OrderPlacementService orderPlacementService;
    @Autowired private MockMvc mockMvc;

    @Test
    void tstInv001_inventoryLifecycleLowStockAndNegativeStockGuard() {
        InventoryItem paneer = inventoryService.createItem(
                "ING-PNR-01",
                "Fresh Malai Paneer",
                "KG",
                new BigDecimal("5.000"),
                new BigDecimal("2.000"),
                new BigDecimal("360.00"),
                1L
        );
        assertThat(paneer.getCurrentQty()).isEqualByComparingTo("5.000");
        assertThat(paneer.isLowStock()).isFalse();

        // Receive 3 KG -> 8 KG
        InventoryItem afterReceipt = inventoryService.receiveStock(paneer.getId(), new BigDecimal("3.000"), "Morning delivery", 1L);
        assertThat(afterReceipt.getCurrentQty()).isEqualByComparingTo("8.000");

        // Wastage of 6.5 KG -> 1.5 KG (triggers low stock <= 2.0 KG)
        InventoryItem afterWastage = inventoryService.recordWastageOrAdjustment(
                paneer.getId(), new BigDecimal("6.500"), StockMovementType.WASTAGE, "Spoilage", 1L);
        assertThat(afterWastage.getCurrentQty()).isEqualByComparingTo("1.500");
        assertThat(afterWastage.isLowStock()).isTrue();
        assertThat(inventoryService.listLowStockItems()).extracting(InventoryItem::getSku).contains("ING-PNR-01");

        // Attempting to deduct more than available throws 409 CONFLICT
        assertThatThrownBy(() -> inventoryService.recordWastageOrAdjustment(
                paneer.getId(), new BigDecimal("2.000"), StockMovementType.WASTAGE, "Over-deduct", 1L))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("Insufficient unreserved stock");
    }

    @Test
    void tstInv002_versionedRecipesAndOrderStockReservationConsumeRelease() {
        InventoryItem tomato = inventoryService.createItem(
                "ING-TOM-02", "Vine Tomatoes", "KG",
                new BigDecimal("4.000"), new BigDecimal("1.000"), new BigDecimal("60.00"), 1L);
        InventoryItem butter = inventoryService.createItem(
                "ING-BUT-02", "White Butter", "KG",
                new BigDecimal("2.000"), new BigDecimal("0.500"), new BigDecimal("500.00"), 1L);

        MenuCategory cat = menuManagementService.createCategory("ERP Curries", 1, 1L);
        MenuItem item = menuManagementService.createItem(new MenuManagementService.SaveMenuItemCommand(
                cat.getId(), "Paneer Makhani", "Rich tomato gravy",
                new BigDecimal("340.00"), DietaryTag.VEG, null, true), null, 1L);

        // Publish v1
        RecipeService.RecipeDetailView v1 = recipeService.createOrUpdateRecipeVersion(
                item.getId(),
                "Paneer Makhani BOM",
                BigDecimal.ONE,
                "Initial version",
                List.of(
                        new RecipeService.IngredientRequirement(tomato.getId(), new BigDecimal("0.250")),
                        new RecipeService.IngredientRequirement(butter.getId(), new BigDecimal("0.050"))
                ),
                1L
        );
        assertThat(v1.activeVersionNumber()).isEqualTo(1);
        // Cost: 0.25*60 + 0.05*500 = 15 + 25 = 40.00
        assertThat(v1.foodCostPerServing()).isEqualByComparingTo("40.00");

        // Publish v2 with updated butter quantity -> version increments cleanly
        RecipeService.RecipeDetailView v2 = recipeService.createOrUpdateRecipeVersion(
                item.getId(),
                "Paneer Makhani BOM",
                BigDecimal.ONE,
                "Richer butter",
                List.of(
                        new RecipeService.IngredientRequirement(tomato.getId(), new BigDecimal("0.250")),
                        new RecipeService.IngredientRequirement(butter.getId(), new BigDecimal("0.100"))
                ),
                1L
        );
        assertThat(v2.activeVersionNumber()).isEqualTo(2);
        assertThat(v2.totalVersions()).isEqualTo(2);
        // Cost: 15 + 50 = 65.00
        assertThat(v2.foodCostPerServing()).isEqualByComparingTo("65.00");

        // Open table & place 2 real orders for reservation/consume and reservation/release tests
        DiningArea area = tableManagementService.createArea("ERP Hall", 1, 1L);
        DiningTable table = tableManagementService.createTable("E-01", 4, area.getId(), 1L);
        var sessionRes = tableSessionService.openSession(table.getId(), table.getTableCode(), 1L);
        var joined = tableSessionService.joinTable(table.getId(), sessionRes.rawJoinCode());
        Long sessionId = sessionRes.session().getId();
        Long customerId = joined.customerSession().getId();

        cartService.addItem(sessionId, item.getId(), 2, null);
        Order orderConsume = orderPlacementService.placeOrderFromCart(sessionId, customerId, "erp-key-1", null);

        recipeService.reserveIngredientsForOrderItem(
                orderConsume.getId(), orderConsume.getItems().get(0).getId(), item.getId(), 2, 1L);
        InventoryItem tomatoReserved = inventoryService.listItems().stream()
                .filter(i -> i.getId().equals(tomato.getId())).findFirst().orElseThrow();
        assertThat(tomatoReserved.getReservedQty()).isEqualByComparingTo("0.500");
        assertThat(tomatoReserved.getAvailableQty()).isEqualByComparingTo("3.500");

        int consumedCount = inventoryService.consumeReservationsForOrder(orderConsume.getId(), 1L);
        assertThat(consumedCount).isEqualTo(2);
        InventoryItem tomatoConsumed = inventoryService.listItems().stream()
                .filter(i -> i.getId().equals(tomato.getId())).findFirst().orElseThrow();
        assertThat(tomatoConsumed.getCurrentQty()).isEqualByComparingTo("3.500");
        assertThat(tomatoConsumed.getReservedQty()).isEqualByComparingTo("0.000");

        // Second order -> reserve then release on cancellation
        cartService.addItem(sessionId, item.getId(), 1, null);
        Order orderRelease = orderPlacementService.placeOrderFromCart(sessionId, customerId, "erp-key-2", null);
        recipeService.reserveIngredientsForOrderItem(
                orderRelease.getId(), orderRelease.getItems().get(0).getId(), item.getId(), 1, 1L);
        int releasedCount = inventoryService.releaseReservationsForOrder(orderRelease.getId(), 1L, "Customer cancelled");
        assertThat(releasedCount).isEqualTo(2);
        InventoryItem tomatoReleased = inventoryService.listItems().stream()
                .filter(i -> i.getId().equals(tomato.getId())).findFirst().orElseThrow();
        assertThat(tomatoReleased.getCurrentQty()).isEqualByComparingTo("3.500");
        assertThat(tomatoReleased.getReservedQty()).isEqualByComparingTo("0.000");
    }

    @Test
    @WithMockUser(username = "waiter1", roles = {"WAITER"})
    void erpEndpointsRejectWaiterWith403() throws Exception {
        mockMvc.perform(get("/api/erp/inventory/items"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/erp/recipes"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "owner1", roles = {"OWNER"})
    void erpEndpointsAllowOwnerToCreateAndQueryInventory() throws Exception {
        mockMvc.perform(post("/api/erp/inventory/items")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sku": "ING-SALT-99",
                                  "name": "Himalayan Pink Salt",
                                  "unitCode": "KG",
                                  "initialQty": 10.000,
                                  "reorderLevel": 2.000,
                                  "unitCost": 80.00
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sku").value("ING-SALT-99"));

        mockMvc.perform(get("/api/erp/inventory/items"))
                .andExpect(status().isOk());
    }
}
