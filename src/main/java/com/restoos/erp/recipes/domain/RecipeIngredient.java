package com.restoos.erp.recipes.domain;

import com.restoos.shared.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "recipe_ingredients")
public class RecipeIngredient extends BaseEntity {

    @Column(name = "recipe_version_id", nullable = false)
    private Long recipeVersionId;

    @Column(name = "inventory_item_id", nullable = false)
    private Long inventoryItemId;

    @Column(name = "quantity_per_serving", nullable = false, precision = 12, scale = 3)
    private BigDecimal quantityPerServing;

    protected RecipeIngredient() {
    }

    public RecipeIngredient(Long recipeVersionId, Long inventoryItemId, BigDecimal quantityPerServing) {
        this.recipeVersionId = recipeVersionId;
        this.inventoryItemId = inventoryItemId;
        this.quantityPerServing = quantityPerServing;
    }

    public Long getRecipeVersionId() {
        return recipeVersionId;
    }

    public Long getInventoryItemId() {
        return inventoryItemId;
    }

    public BigDecimal getQuantityPerServing() {
        return quantityPerServing;
    }
}

