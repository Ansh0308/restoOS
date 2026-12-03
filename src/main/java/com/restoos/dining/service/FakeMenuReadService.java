package com.restoos.dining.service;

import com.restoos.shared.contract.MenuReadContract;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Parallel-development fallback implementing MenuReadContract until Bhavin's menu module (T-02.2) merges.
 */
public class FakeMenuReadService implements MenuReadContract {

    private static final List<MenuItemView> SAMPLE_ITEMS = List.of(
            new MenuItemView(101L, 1L, "Paneer Tikka Masala", new BigDecimal("340.00"), true, true),
            new MenuItemView(102L, 1L, "Butter Garlic Naan", new BigDecimal("85.00"), true, true),
            new MenuItemView(103L, 2L, "Smoked Tandoori Chicken", new BigDecimal("420.00"), true, false),
            new MenuItemView(104L, 3L, "Fresh Lime Soda", new BigDecimal("110.00"), true, true)
    );

    @Override
    public Optional<MenuItemView> findActiveItem(Long menuItemId) {
        return SAMPLE_ITEMS.stream()
                .filter(item -> item.id().equals(menuItemId) && item.available())
                .findFirst();
    }

    @Override
    public List<MenuItemView> findActiveItemsByIds(List<Long> menuItemIds) {
        if (menuItemIds == null || menuItemIds.isEmpty()) {
            return SAMPLE_ITEMS;
        }
        return SAMPLE_ITEMS.stream()
                .filter(item -> menuItemIds.contains(item.id()) && item.available())
                .toList();
    }

    @Override
    public boolean isCategoryActive(Long categoryId) {
        return categoryId != null && categoryId >= 1L && categoryId <= 3L;
    }
}

