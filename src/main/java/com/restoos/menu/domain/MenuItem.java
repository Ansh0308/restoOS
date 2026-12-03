package com.restoos.menu.domain;

import com.restoos.shared.domain.BaseEntity;
import com.restoos.shared.domain.DomainException;
import com.restoos.shared.domain.Money;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Food or beverage catalog item with BigDecimal pricing (FR-004, FR-023, OWN-04/05).
 */
@Entity
@Table(name = "menu_items")
public class MenuItem extends BaseEntity {

    @Column(name = "public_id", nullable = false, unique = true, updatable = false)
    private UUID publicId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private MenuCategory category;

    @Column(name = "name", nullable = false, length = 120)
    private String name;

    @Column(name = "description", columnDefinition = "text")
    private String description;

    @Column(name = "base_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal basePrice;

    @Enumerated(EnumType.STRING)
    @Column(name = "dietary_tag", nullable = false, length = 30)
    private DietaryTag dietaryTag = DietaryTag.VEG;

    @Column(name = "allergen_info", length = 255)
    private String allergenInfo;

    @Column(name = "image_path", length = 255)
    private String imagePath;

    @Column(name = "is_available", nullable = false)
    private boolean available = true;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    protected MenuItem() {
    }

    public MenuItem(
            MenuCategory category,
            String name,
            String description,
            BigDecimal basePrice,
            DietaryTag dietaryTag,
            String allergenInfo,
            String imagePath,
            boolean available
    ) {
        this.publicId = UUID.randomUUID();
        applyFields(category, name, description, basePrice, dietaryTag, allergenInfo, imagePath, available);
        this.active = true;
    }

    public void update(
            MenuCategory category,
            String name,
            String description,
            BigDecimal basePrice,
            DietaryTag dietaryTag,
            String allergenInfo,
            String imagePath,
            boolean available
    ) {
        applyFields(category, name, description, basePrice, dietaryTag, allergenInfo, imagePath, available);
    }

    private void applyFields(
            MenuCategory category,
            String name,
            String description,
            BigDecimal basePrice,
            DietaryTag dietaryTag,
            String allergenInfo,
            String imagePath,
            boolean available
    ) {
        if (category == null) {
            throw DomainException.badRequest("INVALID_CATEGORY", "Menu category is required");
        }
        if (name == null || name.isBlank()) {
            throw DomainException.badRequest("INVALID_ITEM_NAME", "Item name is required");
        }
        Money validatedPrice = Money.of(basePrice);
        this.category = category;
        this.name = name.trim();
        this.description = description != null && !description.isBlank() ? description.trim() : null;
        this.basePrice = validatedPrice.amount();
        this.dietaryTag = dietaryTag != null ? dietaryTag : DietaryTag.VEG;
        this.allergenInfo = allergenInfo != null && !allergenInfo.isBlank() ? allergenInfo.trim() : null;
        if (imagePath != null) {
            this.imagePath = imagePath.isBlank() ? null : imagePath.trim();
        }
        this.available = available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }

    public void archive() {
        this.active = false;
        this.available = false;
    }

    public UUID getPublicId() {
        return publicId;
    }

    public MenuCategory getCategory() {
        return category;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public BigDecimal getBasePrice() {
        return basePrice;
    }

    public DietaryTag getDietaryTag() {
        return dietaryTag;
    }

    public String getAllergenInfo() {
        return allergenInfo;
    }

    public String getImagePath() {
        return imagePath;
    }

    public boolean isAvailable() {
        return available;
    }

    public boolean isActive() {
        return active;
    }
}
