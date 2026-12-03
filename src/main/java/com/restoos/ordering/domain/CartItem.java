package com.restoos.ordering.domain;

import com.restoos.shared.domain.BaseEntity;
import com.restoos.shared.domain.DomainException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/**
 * Server-side cart line scoped to an active TableSession.
 */
@Entity
@Table(name = "cart_items")
public class CartItem extends BaseEntity {

    @Column(name = "table_session_id", nullable = false)
    private Long tableSessionId;

    @Column(name = "menu_item_id", nullable = false)
    private Long menuItemId;

    @Column(name = "quantity", nullable = false)
    private int quantity;

    @Column(name = "special_instructions", length = 255)
    private String specialInstructions;

    protected CartItem() {
    }

    public CartItem(Long tableSessionId, Long menuItemId, int quantity, String specialInstructions) {
        validateQuantity(quantity);
        this.tableSessionId = tableSessionId;
        this.menuItemId = menuItemId;
        this.quantity = quantity;
        this.specialInstructions = normalizeInstructions(specialInstructions);
    }

    public void updateQuantityAndNotes(int quantity, String specialInstructions) {
        validateQuantity(quantity);
        this.quantity = quantity;
        if (specialInstructions != null) {
            this.specialInstructions = normalizeInstructions(specialInstructions);
        }
    }

    public void addQuantity(int delta, String specialInstructions) {
        validateQuantity(this.quantity + delta);
        this.quantity += delta;
        if (specialInstructions != null && !specialInstructions.isBlank()) {
            this.specialInstructions = normalizeInstructions(specialInstructions);
        }
    }

    private static void validateQuantity(int qty) {
        if (qty <= 0 || qty > 50) {
            throw DomainException.badRequest("INVALID_QUANTITY", "Quantity must be between 1 and 50");
        }
    }

    private static String normalizeInstructions(String notes) {
        return notes == null || notes.isBlank() ? null : notes.trim();
    }

    public Long getTableSessionId() {
        return tableSessionId;
    }

    public Long getMenuItemId() {
        return menuItemId;
    }

    public int getQuantity() {
        return quantity;
    }

    public String getSpecialInstructions() {
        return specialInstructions;
    }
}

