package com.restoos.menu.domain;

import com.restoos.shared.domain.BaseEntity;
import com.restoos.shared.domain.DomainException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/**
 * Menu section/category entity (FR-023, OWN-03).
 */
@Entity
@Table(name = "menu_categories")
public class MenuCategory extends BaseEntity {

    @Column(name = "name", nullable = false, unique = true, length = 80)
    private String name;

    @Column(name = "display_order", nullable = false)
    private int displayOrder;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    protected MenuCategory() {
    }

    public MenuCategory(String name, int displayOrder) {
        if (name == null || name.isBlank()) {
            throw DomainException.badRequest("INVALID_CATEGORY_NAME", "Category name is required");
        }
        this.name = name.trim();
        this.displayOrder = displayOrder;
        this.active = true;
    }

    public void update(String name, int displayOrder, boolean active) {
        if (name == null || name.isBlank()) {
            throw DomainException.badRequest("INVALID_CATEGORY_NAME", "Category name is required");
        }
        this.name = name.trim();
        this.displayOrder = displayOrder;
        this.active = active;
    }

    public String getName() {
        return name;
    }

    public int getDisplayOrder() {
        return displayOrder;
    }

    public boolean isActive() {
        return active;
    }
}
