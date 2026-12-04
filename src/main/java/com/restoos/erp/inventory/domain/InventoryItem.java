package com.restoos.erp.inventory.domain;

import com.restoos.shared.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "inventory_items")
public class InventoryItem extends BaseEntity {

    @Column(name = "public_id", nullable = false, unique = true)
    private UUID publicId;

    @Column(nullable = false, unique = true, length = 40)
    private String sku;

    @Column(nullable = false, length = 160)
    private String name;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "unit_id", nullable = false)
    private UnitOfMeasure unit;

    @Column(name = "current_qty", nullable = false, precision = 12, scale = 3)
    private BigDecimal currentQty;

    @Column(name = "reserved_qty", nullable = false, precision = 12, scale = 3)
    private BigDecimal reservedQty;

    @Column(name = "reorder_level", nullable = false, precision = 12, scale = 3)
    private BigDecimal reorderLevel;

    @Column(name = "unit_cost", nullable = false, precision = 12, scale = 2)
    private BigDecimal unitCost;

    @Column(nullable = false)
    private boolean active = true;

    @Version
    @Column(nullable = false)
    private Long version;

    protected InventoryItem() {
    }

    public InventoryItem(
            String sku,
            String name,
            UnitOfMeasure unit,
            BigDecimal currentQty,
            BigDecimal reorderLevel,
            BigDecimal unitCost
    ) {
        this.publicId = UUID.randomUUID();
        this.sku = sku;
        this.name = name;
        this.unit = unit;
        this.currentQty = currentQty;
        this.reservedQty = BigDecimal.ZERO;
        this.reorderLevel = reorderLevel;
        this.unitCost = unitCost;
        this.active = true;
    }

    public BigDecimal getAvailableQty() {
        return currentQty.subtract(reservedQty);
    }

    public boolean isLowStock() {
        return active && currentQty.compareTo(reorderLevel) <= 0;
    }

    public UUID getPublicId() {
        return publicId;
    }

    public String getSku() {
        return sku;
    }

    public String getName() {
        return name;
    }

    public UnitOfMeasure getUnit() {
        return unit;
    }

    public BigDecimal getCurrentQty() {
        return currentQty;
    }

    public BigDecimal getReservedQty() {
        return reservedQty;
    }

    public BigDecimal getReorderLevel() {
        return reorderLevel;
    }

    public BigDecimal getUnitCost() {
        return unitCost;
    }

    public boolean isActive() {
        return active;
    }

    public Long getVersion() {
        return version;
    }
}

