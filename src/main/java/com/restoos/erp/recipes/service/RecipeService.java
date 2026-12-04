package com.restoos.erp.recipes.service;

import com.restoos.audit.ActorType;
import com.restoos.audit.AuditService;
import com.restoos.erp.inventory.domain.InventoryItem;
import com.restoos.erp.inventory.domain.StockReservation;
import com.restoos.erp.inventory.repository.InventoryItemRepository;
import com.restoos.erp.inventory.service.InventoryService;
import com.restoos.erp.recipes.domain.Recipe;
import com.restoos.erp.recipes.domain.RecipeIngredient;
import com.restoos.erp.recipes.domain.RecipeVersion;
import com.restoos.erp.recipes.repository.RecipeIngredientRepository;
import com.restoos.erp.recipes.repository.RecipeRepository;
import com.restoos.erp.recipes.repository.RecipeVersionRepository;
import com.restoos.shared.contract.MenuReadContract;
import com.restoos.shared.domain.DomainException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Core Phase 3 Recipe / BOM service (FR-033, SUP-INV-001).
 * Maintains immutable recipe versions so historical food-cost snapshots remain intact.
 */
@Service
public class RecipeService {

    private final RecipeRepository recipeRepository;
    private final RecipeVersionRepository versionRepository;
    private final RecipeIngredientRepository ingredientRepository;
    private final InventoryItemRepository inventoryItemRepository;
    private final InventoryService inventoryService;
    private final MenuReadContract menuReadContract;
    private final AuditService auditService;

    public RecipeService(
            RecipeRepository recipeRepository,
            RecipeVersionRepository versionRepository,
            RecipeIngredientRepository ingredientRepository,
            InventoryItemRepository inventoryItemRepository,
            InventoryService inventoryService,
            MenuReadContract menuReadContract,
            AuditService auditService
    ) {
        this.recipeRepository = recipeRepository;
        this.versionRepository = versionRepository;
        this.ingredientRepository = ingredientRepository;
        this.inventoryItemRepository = inventoryItemRepository;
        this.inventoryService = inventoryService;
        this.menuReadContract = menuReadContract;
        this.auditService = auditService;
    }

    @Transactional
    public RecipeDetailView createOrUpdateRecipeVersion(
            Long menuItemId,
            String recipeName,
            BigDecimal yieldServings,
            String notes,
            List<IngredientRequirement> requirements,
            Long actorStaffId
    ) {
        if (requirements == null || requirements.isEmpty()) {
            throw DomainException.badRequest("RECIPE_EMPTY", "Recipe must contain at least one ingredient.");
        }
        BigDecimal safeYield = yieldServings != null ? yieldServings : BigDecimal.ONE;
        if (safeYield.compareTo(BigDecimal.ZERO) <= 0) {
            throw DomainException.badRequest("RECIPE_INVALID_YIELD", "Yield servings must be positive.");
        }

        String resolvedName = recipeName;
        if (resolvedName == null || resolvedName.isBlank()) {
            resolvedName = menuReadContract.findActiveItem(menuItemId)
                    .map(MenuReadContract.MenuItemView::name)
                    .orElse("Recipe #" + menuItemId);
        }

        Set<Long> seenItems = new HashSet<>();
        for (IngredientRequirement req : requirements) {
            if (req.quantityPerServing() == null || req.quantityPerServing().compareTo(BigDecimal.ZERO) <= 0) {
                throw DomainException.badRequest("RECIPE_INVALID_QTY", "Ingredient quantity must be positive.");
            }
            if (!seenItems.add(req.inventoryItemId())) {
                throw DomainException.badRequest("RECIPE_DUPLICATE_INGREDIENT",
                        "Duplicate inventory item in recipe: " + req.inventoryItemId());
            }
            if (!inventoryItemRepository.existsById(req.inventoryItemId())) {
                throw DomainException.notFound("INVENTORY_ITEM_NOT_FOUND",
                        "Inventory item not found: " + req.inventoryItemId());
            }
        }

        final String finalName = resolvedName.trim();
        Recipe recipe = recipeRepository.findByMenuItemId(menuItemId)
                .orElseGet(() -> recipeRepository.save(new Recipe(menuItemId, finalName)));

        int nextVersion = versionRepository.findTopByRecipeIdOrderByVersionNumberDesc(recipe.getId())
                .map(v -> v.getVersionNumber() + 1)
                .orElse(1);

        RecipeVersion savedVersion = versionRepository.save(
                new RecipeVersion(recipe.getId(), nextVersion, safeYield, notes, actorStaffId));

        for (IngredientRequirement req : requirements) {
            ingredientRepository.save(new RecipeIngredient(
                    savedVersion.getId(), req.inventoryItemId(), req.quantityPerServing()));
        }

        recipe.activateVersion(savedVersion.getId(), finalName);
        recipeRepository.save(recipe);

        auditService.record(
                ActorType.STAFF,
                actorStaffId,
                "RECIPE_VERSION_CREATED",
                "Recipe",
                String.valueOf(recipe.getId()),
                null,
                "{\"version\":" + nextVersion + "}",
                "Published recipe version " + nextVersion
        );

        return getRecipeDetail(recipe.getId());
    }

    @Transactional(readOnly = true)
    public List<RecipeSummaryView> listRecipes() {
        List<Recipe> recipes = recipeRepository.findAllByOrderByNameAsc();
        List<RecipeSummaryView> result = new ArrayList<>();
        for (Recipe r : recipes) {
            RecipeVersion active = r.getActiveVersionId() != null
                    ? versionRepository.findById(r.getActiveVersionId()).orElse(null)
                    : null;
            BigDecimal foodCost = active != null ? calculateFoodCostPerServing(active.getId()) : BigDecimal.ZERO;
            result.add(new RecipeSummaryView(
                    r.getId(),
                    r.getMenuItemId(),
                    r.getName(),
                    active != null ? active.getVersionNumber() : 0,
                    foodCost
            ));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public RecipeDetailView getRecipeDetail(Long recipeId) {
        Recipe recipe = recipeRepository.findById(recipeId)
                .orElseThrow(() -> DomainException.notFound("RECIPE_NOT_FOUND", "Recipe not found: " + recipeId));
        List<RecipeVersion> versions = versionRepository.findByRecipeIdOrderByVersionNumberDesc(recipe.getId());
        RecipeVersion active = recipe.getActiveVersionId() != null
                ? versions.stream().filter(v -> v.getId().equals(recipe.getActiveVersionId())).findFirst().orElse(null)
                : (versions.isEmpty() ? null : versions.get(0));

        List<RecipeIngredientView> ingredientViews = List.of();
        BigDecimal foodCost = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        if (active != null) {
            List<RecipeIngredient> lines = ingredientRepository.findByRecipeVersionIdOrderByIdAsc(active.getId());
            Map<Long, InventoryItem> itemMap = inventoryItemRepository
                    .findAllById(lines.stream().map(RecipeIngredient::getInventoryItemId).toList())
                    .stream()
                    .collect(Collectors.toMap(InventoryItem::getId, Function.identity()));
            ingredientViews = lines.stream().map(line -> {
                InventoryItem item = itemMap.get(line.getInventoryItemId());
                BigDecimal lineCost = item != null
                        ? line.getQuantityPerServing().multiply(item.getUnitCost()).setScale(2, RoundingMode.HALF_UP)
                        : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
                return new RecipeIngredientView(
                        line.getInventoryItemId(),
                        item != null ? item.getSku() : "UNKNOWN",
                        item != null ? item.getName() : "Unknown",
                        item != null ? item.getUnit().getCode() : "",
                        line.getQuantityPerServing(),
                        lineCost
                );
            }).toList();
            foodCost = calculateFoodCostPerServing(active.getId());
        }

        return new RecipeDetailView(
                recipe.getId(),
                recipe.getMenuItemId(),
                recipe.getName(),
                active != null ? active.getVersionNumber() : 0,
                active != null ? active.getYieldServings() : BigDecimal.ONE,
                foodCost,
                ingredientViews,
                versions.size()
        );
    }

    @Transactional(readOnly = true)
    public BigDecimal calculateFoodCostPerServing(Long recipeVersionId) {
        RecipeVersion version = versionRepository.findById(recipeVersionId)
                .orElseThrow(() -> DomainException.notFound("RECIPE_VERSION_NOT_FOUND", "Recipe version not found."));
        List<RecipeIngredient> lines = ingredientRepository.findByRecipeVersionIdOrderByIdAsc(recipeVersionId);
        Map<Long, InventoryItem> itemMap = inventoryItemRepository
                .findAllById(lines.stream().map(RecipeIngredient::getInventoryItemId).toList())
                .stream()
                .collect(Collectors.toMap(InventoryItem::getId, Function.identity()));

        BigDecimal totalCost = BigDecimal.ZERO;
        for (RecipeIngredient line : lines) {
            InventoryItem item = itemMap.get(line.getInventoryItemId());
            if (item != null) {
                totalCost = totalCost.add(line.getQuantityPerServing().multiply(item.getUnitCost()));
            }
        }
        return totalCost.divide(version.getYieldServings(), 2, RoundingMode.HALF_UP);
    }

    @Transactional
    public List<StockReservation> reserveIngredientsForOrderItem(
            Long orderId,
            Long orderItemId,
            Long menuItemId,
            int orderQuantity,
            Long actorStaffId
    ) {
        if (orderQuantity <= 0) {
            throw DomainException.badRequest("RECIPE_INVALID_ORDER_QTY", "Order quantity must be positive.");
        }
        Recipe recipe = recipeRepository.findByMenuItemId(menuItemId).orElse(null);
        if (recipe == null || recipe.getActiveVersionId() == null) {
            return List.of();
        }
        RecipeVersion version = versionRepository.findById(recipe.getActiveVersionId()).orElse(null);
        if (version == null) {
            return List.of();
        }
        List<RecipeIngredient> ingredients = ingredientRepository.findByRecipeVersionIdOrderByIdAsc(version.getId());
        List<StockReservation> reservations = new ArrayList<>();
        BigDecimal qtyMultiplier = BigDecimal.valueOf(orderQuantity)
                .divide(version.getYieldServings(), 6, RoundingMode.HALF_UP);

        for (RecipeIngredient ing : ingredients) {
            BigDecimal requiredQty = ing.getQuantityPerServing()
                    .multiply(qtyMultiplier)
                    .setScale(3, RoundingMode.HALF_UP);
            if (requiredQty.compareTo(BigDecimal.ZERO) > 0) {
                reservations.add(inventoryService.reserveForOrder(
                        orderId, orderItemId, ing.getInventoryItemId(), requiredQty, actorStaffId));
            }
        }
        return reservations;
    }

    public record IngredientRequirement(Long inventoryItemId, BigDecimal quantityPerServing) {
    }

    public record RecipeSummaryView(
            Long recipeId,
            Long menuItemId,
            String name,
            int activeVersionNumber,
            BigDecimal foodCostPerServing
    ) {
    }

    public record RecipeIngredientView(
            Long inventoryItemId,
            String sku,
            String itemName,
            String unitCode,
            BigDecimal quantityPerServing,
            BigDecimal estimatedCost
    ) {
    }

    public record RecipeDetailView(
            Long recipeId,
            Long menuItemId,
            String name,
            int activeVersionNumber,
            BigDecimal yieldServings,
            BigDecimal foodCostPerServing,
            List<RecipeIngredientView> ingredients,
            int totalVersions
    ) {
    }
}
