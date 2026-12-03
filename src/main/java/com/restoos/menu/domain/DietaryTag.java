package com.restoos.menu.domain;

/**
 * Dietary classification tags for RestoOS menu items (FR-004, FR-023).
 */
public enum DietaryTag {
    VEG("Veg", true),
    VEGAN("Vegan", true),
    EGG("Egg", false),
    NON_VEG("Non-Veg", false);

    private final String label;
    private final boolean vegetarian;

    DietaryTag(String label, boolean vegetarian) {
        this.label = label;
        this.vegetarian = vegetarian;
    }

    public String getLabel() {
        return label;
    }

    public boolean isVegetarian() {
        return vegetarian;
    }
}
