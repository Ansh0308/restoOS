package com.restoos.menu.service;

import com.restoos.menu.domain.MenuItem;
import com.restoos.menu.repository.MenuCategoryRepository;
import com.restoos.menu.repository.MenuItemRepository;
import com.restoos.shared.contract.MenuReadContract;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * PostgreSQL-backed implementation of MenuReadContract (FR-004, FR-023).
 * Replaces DiningFallbackConfiguration's FakeMenuReadService for dining and ordering consumers.
 */
@Service
@Transactional(readOnly = true)
public class MenuReadService implements MenuReadContract {

    private final MenuItemRepository itemRepository;
    private final MenuCategoryRepository categoryRepository;

    public MenuReadService(MenuItemRepository itemRepository, MenuCategoryRepository categoryRepository) {
        this.itemRepository = itemRepository;
        this.categoryRepository = categoryRepository;
    }

    @Override
    public Optional<MenuItemView> findActiveItem(Long menuItemId) {
        if (menuItemId == null) {
            return Optional.empty();
        }
        return itemRepository.findActiveWithCategoryById(menuItemId)
                .map(MenuReadService::toView);
    }

    @Override
    public List<MenuItemView> findActiveItemsByIds(List<Long> menuItemIds) {
        List<MenuItem> items = (menuItemIds == null || menuItemIds.isEmpty())
                ? itemRepository.findAllSellableWithCategory()
                : itemRepository.findSellableByIds(menuItemIds);
        return items.stream()
                .map(MenuReadService::toView)
                .toList();
    }

    @Override
    public boolean isCategoryActive(Long categoryId) {
        return categoryId != null && categoryRepository.existsByIdAndActiveTrue(categoryId);
    }

    private static MenuItemView toView(MenuItem item) {
        return new MenuItemView(
                item.getId(),
                item.getCategory().getId(),
                item.getName(),
                item.getBasePrice(),
                item.isAvailable(),
                item.getDietaryTag().isVegetarian()
        );
    }
}
