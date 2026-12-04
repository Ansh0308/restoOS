package com.restoos.erp.recipes.domain;

import com.restoos.shared.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "recipe_versions")
public class RecipeVersion extends BaseEntity {

    @Column(name = "recipe_id", nullable = false)
    private Long recipeId;

    @Column(name = "version_number", nullable = false)
    private Integer versionNumber;

    @Column(name = "yield_servings", nullable = false, precision = 10, scale = 2)
    private BigDecimal yieldServings;

    @Column(length = 500)
    private String notes;

    @Column(name = "created_by")
    private Long createdBy;

    protected RecipeVersion() {
    }

    public RecipeVersion(Long recipeId, Integer versionNumber, BigDecimal yieldServings, String notes, Long createdBy) {
        this.recipeId = recipeId;
        this.versionNumber = versionNumber;
        this.yieldServings = yieldServings;
        this.notes = notes;
        this.createdBy = createdBy;
    }

    public Long getRecipeId() {
        return recipeId;
    }

    public Integer getVersionNumber() {
        return versionNumber;
    }

    public BigDecimal getYieldServings() {
        return yieldServings;
    }

    public String getNotes() {
        return notes;
    }

    public Long getCreatedBy() {
        return createdBy;
    }
}

