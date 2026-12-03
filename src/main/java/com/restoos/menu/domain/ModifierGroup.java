package com.restoos.menu.domain;

import com.restoos.shared.domain.BaseEntity;
import com.restoos.shared.domain.DomainException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Variant or add-on modifier group attached to a MenuItem (FR-004, FR-023, OWN-06).
 */
@Entity
@Table(name = "modifier_groups")
public class ModifierGroup extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "menu_item_id", nullable = false)
    private MenuItem menuItem;

    @Column(name = "name", nullable = false, length = 80)
    private String name;

    @Column(name = "is_required", nullable = false)
    private boolean required;

    @Column(name = "max_select", nullable = false)
    private int maxSelect = 1;

    protected ModifierGroup() {
    }

    public ModifierGroup(MenuItem menuItem, String name, boolean required, int maxSelect) {
        if (menuItem == null) {
            throw DomainException.badRequest("INVALID_MENU_ITEM", "Menu item is required");
        }
        if (name == null || name.isBlank()) {
            throw DomainException.badRequest("INVALID_GROUP_NAME", "Modifier group name is required");
        }
        if (maxSelect <= 0) {
            throw DomainException.badRequest("INVALID_MAX_SELECT", "Max select must be at least 1");
        }
        this.menuItem = menuItem;
        this.name = name.trim();
        this.required = required;
        this.maxSelect = maxSelect;
    }

    public MenuItem getMenuItem() {
        return menuItem;
    }

    public String getName() {
        return name;
    }

    public boolean isRequired() {
        return required;
    }

    public int getMaxSelect() {
        return maxSelect;
    }
}
