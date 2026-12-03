package com.restoos.tablemanagement.domain;

import com.restoos.shared.domain.BaseEntity;
import com.restoos.shared.domain.DomainException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.util.UUID;

/**
 * Physical dining table entity (FR-002, OWN-07). Waiter assignment is excluded in MVP (FR-030 deferred).
 */
@Entity
@Table(name = "dining_tables")
public class DiningTable extends BaseEntity {

    @Column(name = "public_id", nullable = false, unique = true, updatable = false)
    private UUID publicId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "dining_area_id")
    private DiningArea diningArea;

    @Column(name = "table_code", nullable = false, unique = true, length = 20)
    private String tableCode;

    @Column(name = "capacity", nullable = false)
    private int capacity;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    protected DiningTable() {
    }

    public DiningTable(String tableCode, int capacity, DiningArea diningArea) {
        if (tableCode == null || tableCode.isBlank()) {
            throw DomainException.badRequest("INVALID_TABLE_CODE", "Table code is required");
        }
        if (capacity <= 0) {
            throw DomainException.badRequest("INVALID_CAPACITY", "Table capacity must be positive");
        }
        this.publicId = UUID.randomUUID();
        this.tableCode = tableCode.trim().toUpperCase();
        this.capacity = capacity;
        this.diningArea = diningArea;
        this.active = true;
    }

    public void update(int capacity, DiningArea diningArea, boolean active) {
        if (capacity <= 0) {
            throw DomainException.badRequest("INVALID_CAPACITY", "Table capacity must be positive");
        }
        this.capacity = capacity;
        this.diningArea = diningArea;
        this.active = active;
    }

    public UUID getPublicId() {
        return publicId;
    }

    public DiningArea getDiningArea() {
        return diningArea;
    }

    public String getTableCode() {
        return tableCode;
    }

    public int getCapacity() {
        return capacity;
    }

    public boolean isActive() {
        return active;
    }
}
