package com.restoos.menu.domain;

import com.restoos.shared.domain.BaseEntity;
import com.restoos.shared.domain.DomainException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Selectable modifier option with BigDecimal price delta (FR-004, FR-023, OWN-06).
 */
@Entity
@Table(name = "modifier_options")
public class ModifierOption extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "modifier_group_id", nullable = false)
    private ModifierGroup modifierGroup;

    @Column(name = "name", nullable = false, length = 80)
    private String name;

    @Column(name = "price_delta", nullable = false, precision = 12, scale = 2)
    private BigDecimal priceDelta = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

    @Column(name = "is_available", nullable = false)
    private boolean available = true;

    protected ModifierOption() {
    }

    public ModifierOption(ModifierGroup modifierGroup, String name, BigDecimal priceDelta) {
        if (modifierGroup == null) {
            throw DomainException.badRequest("INVALID_MODIFIER_GROUP", "Modifier group is required");
        }
        if (name == null || name.isBlank()) {
            throw DomainException.badRequest("INVALID_OPTION_NAME", "Modifier option name is required");
        }
        if (priceDelta == null) {
            throw DomainException.badRequest("INVALID_PRICE_DELTA", "Price delta is required");
        }
        this.modifierGroup = modifierGroup;
        this.name = name.trim();
        this.priceDelta = priceDelta.setScale(2, RoundingMode.HALF_UP);
        this.available = true;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }

    public ModifierGroup getModifierGroup() {
        return modifierGroup;
    }

    public String getName() {
        return name;
    }

    public BigDecimal getPriceDelta() {
        return priceDelta;
    }

    public boolean isAvailable() {
        return available;
    }
}
