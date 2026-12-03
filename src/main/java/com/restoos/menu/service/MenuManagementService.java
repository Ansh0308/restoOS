package com.restoos.menu.service;

import com.restoos.audit.ActorType;
import com.restoos.audit.AuditService;
import com.restoos.menu.domain.DietaryTag;
import com.restoos.menu.domain.MenuCategory;
import com.restoos.menu.domain.MenuItem;
import com.restoos.menu.domain.ModifierGroup;
import com.restoos.menu.domain.ModifierOption;
import com.restoos.menu.repository.MenuCategoryRepository;
import com.restoos.menu.repository.MenuItemRepository;
import com.restoos.menu.repository.ModifierGroupRepository;
import com.restoos.menu.repository.ModifierOptionRepository;
import com.restoos.shared.domain.DomainException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Manages menu categories, food items, BigDecimal pricing, image uploads, and modifiers (FR-023, OWN-03..06).
 */
@Service
public class MenuManagementService {

    private final MenuCategoryRepository categoryRepository;
    private final MenuItemRepository itemRepository;
    private final ModifierGroupRepository modifierGroupRepository;
    private final ModifierOptionRepository modifierOptionRepository;
    private final MediaStorage mediaStorage;
    private final AuditService auditService;

    public MenuManagementService(
            MenuCategoryRepository categoryRepository,
            MenuItemRepository itemRepository,
            ModifierGroupRepository modifierGroupRepository,
            ModifierOptionRepository modifierOptionRepository,
            MediaStorage mediaStorage,
            AuditService auditService
    ) {
        this.categoryRepository = categoryRepository;
        this.itemRepository = itemRepository;
        this.modifierGroupRepository = modifierGroupRepository;
        this.modifierOptionRepository = modifierOptionRepository;
        this.mediaStorage = mediaStorage;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<MenuCategory> listCategories() {
        return categoryRepository.findAllByOrderByDisplayOrderAscNameAsc();
    }

    @Transactional(readOnly = true)
    public List<MenuCategory> listActiveCategories() {
        return categoryRepository.findAllByActiveTrueOrderByDisplayOrderAscNameAsc();
    }

    @Transactional
    public MenuCategory createCategory(String name, int displayOrder, Long actorId) {
        String normalized = name != null ? name.trim() : "";
        if (normalized.isEmpty()) {
            throw DomainException.badRequest("INVALID_CATEGORY_NAME", "Category name is required");
        }
        if (categoryRepository.existsByNameIgnoreCase(normalized)) {
            throw DomainException.conflict("DUPLICATE_CATEGORY", "Menu category already exists: " + normalized);
        }
        MenuCategory saved = categoryRepository.save(new MenuCategory(normalized, displayOrder));
        auditService.record(ActorType.STAFF, actorId, "MENU_CATEGORY_CREATED", "MenuCategory",
                saved.getId().toString(), null, "{\"name\":\"" + saved.getName() + "\"}", "Category created");
        return saved;
    }

    @Transactional
    public MenuCategory updateCategory(Long categoryId, String name, int displayOrder, boolean active, Long actorId) {
        MenuCategory category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> DomainException.notFound("CATEGORY_NOT_FOUND", "Category not found: " + categoryId));
        category.update(name, displayOrder, active);
        MenuCategory saved = categoryRepository.save(category);
        auditService.record(ActorType.STAFF, actorId, "MENU_CATEGORY_UPDATED", "MenuCategory",
                saved.getId().toString(), null,
                "{\"name\":\"" + saved.getName() + "\",\"active\":" + saved.isActive() + "}",
                "Category updated");
        return saved;
    }

    @Transactional(readOnly = true)
    public List<MenuItem> listItems(Long categoryId, String search) {
        List<MenuItem> items = itemRepository.findAllActiveWithCategory();
        return items.stream()
                .filter(i -> categoryId == null || i.getCategory().getId().equals(categoryId))
                .filter(i -> search == null || search.isBlank()
                        || i.getName().toLowerCase().contains(search.trim().toLowerCase()))
                .toList();
    }

    @Transactional(readOnly = true)
    public MenuItem getItem(Long itemId) {
        return itemRepository.findActiveWithCategoryById(itemId)
                .or(() -> itemRepository.findById(itemId).filter(MenuItem::isActive))
                .orElseThrow(() -> DomainException.notFound("MENU_ITEM_NOT_FOUND", "Menu item not found: " + itemId));
    }

    @Transactional
    public MenuItem createItem(SaveMenuItemCommand command, MultipartFile imageFile, Long actorId) {
        MenuCategory category = categoryRepository.findById(command.categoryId())
                .orElseThrow(() -> DomainException.notFound("CATEGORY_NOT_FOUND", "Category not found: " + command.categoryId()));
        String imagePath = imageFile != null && !imageFile.isEmpty()
                ? mediaStorage.storeMenuImage(imageFile)
                : null;
        MenuItem item = new MenuItem(
                category,
                command.name(),
                command.description(),
                command.basePrice(),
                command.dietaryTag(),
                command.allergenInfo(),
                imagePath,
                command.available()
        );
        MenuItem saved = itemRepository.save(item);
        auditService.record(ActorType.STAFF, actorId, "MENU_ITEM_CREATED", "MenuItem",
                saved.getId().toString(), null,
                "{\"name\":\"" + saved.getName() + "\",\"basePrice\":" + saved.getBasePrice() + "}",
                "Menu item created");
        return saved;
    }

    @Transactional
    public MenuItem updateItem(Long itemId, SaveMenuItemCommand command, MultipartFile imageFile, Long actorId) {
        MenuItem item = getItem(itemId);
        BigDecimal previousPrice = item.getBasePrice();
        MenuCategory category = categoryRepository.findById(command.categoryId())
                .orElseThrow(() -> DomainException.notFound("CATEGORY_NOT_FOUND", "Category not found: " + command.categoryId()));
        String imagePath = imageFile != null && !imageFile.isEmpty()
                ? mediaStorage.storeMenuImage(imageFile)
                : item.getImagePath();
        item.update(
                category,
                command.name(),
                command.description(),
                command.basePrice(),
                command.dietaryTag(),
                command.allergenInfo(),
                imagePath,
                command.available()
        );
        MenuItem saved = itemRepository.save(item);
        auditService.record(ActorType.STAFF, actorId, "MENU_ITEM_UPDATED", "MenuItem",
                saved.getId().toString(),
                "{\"basePrice\":" + previousPrice + "}",
                "{\"name\":\"" + saved.getName() + "\",\"basePrice\":" + saved.getBasePrice() + "}",
                "Menu item updated");
        return saved;
    }

    @Transactional
    public MenuItem toggleAvailability(Long itemId, boolean available, Long actorId) {
        MenuItem item = getItem(itemId);
        boolean previous = item.isAvailable();
        item.setAvailable(available);
        MenuItem saved = itemRepository.save(item);
        auditService.record(ActorType.STAFF, actorId, "MENU_ITEM_AVAILABILITY_CHANGED", "MenuItem",
                saved.getId().toString(),
                "{\"available\":" + previous + "}",
                "{\"available\":" + available + "}",
                "Availability toggled");
        return saved;
    }

    @Transactional
    public void archiveItem(Long itemId, Long actorId) {
        MenuItem item = getItem(itemId);
        item.archive();
        itemRepository.save(item);
        auditService.record(ActorType.STAFF, actorId, "MENU_ITEM_ARCHIVED", "MenuItem",
                item.getId().toString(), "{\"active\":true}", "{\"active\":false}",
                "Soft-archived to preserve historical order snapshots");
    }

    @Transactional(readOnly = true)
    public List<ModifierGroupView> listModifierGroups(Long itemId) {
        getItem(itemId);
        List<ModifierGroup> groups = modifierGroupRepository.findByMenuItemIdOrderByIdAsc(itemId);
        if (groups.isEmpty()) {
            return List.of();
        }
        List<Long> groupIds = groups.stream().map(ModifierGroup::getId).toList();
        Map<Long, List<ModifierOption>> optionsByGroup = modifierOptionRepository
                .findByModifierGroupIdInOrderByIdAsc(groupIds)
                .stream()
                .collect(Collectors.groupingBy(o -> o.getModifierGroup().getId()));
        return groups.stream()
                .map(g -> new ModifierGroupView(g, optionsByGroup.getOrDefault(g.getId(), List.of())))
                .toList();
    }

    @Transactional
    public ModifierGroup addModifierGroup(Long itemId, String name, boolean required, int maxSelect, Long actorId) {
        MenuItem item = getItem(itemId);
        ModifierGroup saved = modifierGroupRepository.save(new ModifierGroup(item, name, required, maxSelect));
        auditService.record(ActorType.STAFF, actorId, "MODIFIER_GROUP_CREATED", "ModifierGroup",
                saved.getId().toString(), null, "{\"name\":\"" + saved.getName() + "\"}",
                "Modifier group added to item #" + itemId);
        return saved;
    }

    @Transactional
    public ModifierOption addModifierOption(Long groupId, String name, BigDecimal priceDelta, Long actorId) {
        ModifierGroup group = modifierGroupRepository.findById(groupId)
                .orElseThrow(() -> DomainException.notFound("MODIFIER_GROUP_NOT_FOUND", "Modifier group not found: " + groupId));
        ModifierOption saved = modifierOptionRepository.save(new ModifierOption(group, name, priceDelta));
        auditService.record(ActorType.STAFF, actorId, "MODIFIER_OPTION_CREATED", "ModifierOption",
                saved.getId().toString(), null,
                "{\"name\":\"" + saved.getName() + "\",\"priceDelta\":" + saved.getPriceDelta() + "}",
                "Modifier option added");
        return saved;
    }

    @Transactional
    public ModifierOption toggleModifierOptionAvailability(Long optionId, boolean available, Long actorId) {
        ModifierOption option = modifierOptionRepository.findById(optionId)
                .orElseThrow(() -> DomainException.notFound("MODIFIER_OPTION_NOT_FOUND", "Modifier option not found: " + optionId));
        option.setAvailable(available);
        ModifierOption saved = modifierOptionRepository.save(option);
        auditService.record(ActorType.STAFF, actorId, "MODIFIER_OPTION_AVAILABILITY_CHANGED", "ModifierOption",
                saved.getId().toString(), null, "{\"available\":" + available + "}",
                "Modifier option availability updated");
        return saved;
    }

    public record SaveMenuItemCommand(
            Long categoryId,
            String name,
            String description,
            BigDecimal basePrice,
            DietaryTag dietaryTag,
            String allergenInfo,
            boolean available
    ) {
    }

    public record ModifierGroupView(ModifierGroup group, List<ModifierOption> options) {
    }
}
