package com.restoos.tablemanagement.domain;

import com.restoos.shared.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/**
 * Optional restaurant floor area grouping physical dining tables (FR-002, OWN-07).
 */
@Entity
@Table(name = "dining_areas")
public class DiningArea extends BaseEntity {

    @Column(name = "name", nullable = false, unique = true, length = 80)
    private String name;

    @Column(name = "display_order", nullable = false)
    private int displayOrder;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    protected DiningArea() {
    }

    public DiningArea(String name, int displayOrder) {
        this.name = name.trim();
        this.displayOrder = displayOrder;
        this.active = true;
    }

    public void update(String name, int displayOrder, boolean active) {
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
