package com.restoos.shared.contract;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Cross-module read contract for active menu items and categories.
 * Implemented by Bhavin's menu module; mocked by Ansh's FakeMenuReadService during EXEC-02.
 */
public interface MenuReadContract {

    Optional<MenuItemView> findActiveItem(Long menuItemId);

    List<MenuItemView> findActiveItemsByIds(List<Long> menuItemIds);

    boolean isCategoryActive(Long categoryId);

    record MenuItemView(
            Long id,
            Long categoryId,
            String name,
            BigDecimal unitPrice,
            boolean available,
            boolean vegetarian
    ) {
    }
}

