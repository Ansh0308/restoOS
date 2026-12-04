package com.restoos.erp.recipes.domain;

import com.restoos.shared.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "recipes")
public class Recipe extends BaseEntity {

    @Column(name = "menu_item_id", nullable = false, unique = true)
    private Long menuItemId;

    @Column(nullable = false, length = 160)
    private String name;

    @Column(name = "active_version_id")
    private Long activeVersionId;

    @Version
    @Column(nullable = false)
    private Long version;

    protected Recipe() {
    }

    public Recipe(Long menuItemId, String name) {
        this.menuItemId = menuItemId;
        this.name = name;
    }

    public void activateVersion(Long versionId, String updatedName) {
        this.activeVersionId = versionId;
        if (updatedName != null && !updatedName.isBlank()) {
            this.name = updatedName.trim();
        }
    }

    public Long getMenuItemId() {
        return menuItemId;
    }

    public String getName() {
        return name;
    }

    public Long getActiveVersionId() {
        return activeVersionId;
    }

    public Long getVersion() {
        return version;
    }
}

