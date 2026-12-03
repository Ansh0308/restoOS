package com.restoos.menu.web;

import com.restoos.identity.service.StaffPrincipal;
import com.restoos.menu.domain.DietaryTag;
import com.restoos.menu.domain.MenuItem;
import com.restoos.menu.service.MenuManagementService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;

/**
 * Owner/Manager menu category, food item, and modifier management (OWN-03..06, FR-023).
 */
@Controller
@RequestMapping("/admin/menu")
@PreAuthorize("hasAnyRole('OWNER', 'MANAGER')")
public class AdminMenuController {

    private final MenuManagementService menuService;

    public AdminMenuController(MenuManagementService menuService) {
        this.menuService = menuService;
    }

    @GetMapping("/categories")
    public String categories(Model model, @AuthenticationPrincipal StaffPrincipal principal) {
        model.addAttribute("categories", menuService.listCategories());
        populateStaffHeader(model, principal);
        return "menu/categories";
    }

    @PostMapping("/categories")
    public String createCategory(
            @RequestParam @NotBlank @Size(max = 80) String name,
            @RequestParam(defaultValue = "0") int displayOrder,
            @AuthenticationPrincipal StaffPrincipal principal,
            RedirectAttributes redirectAttributes
    ) {
        menuService.createCategory(name, displayOrder, actorId(principal));
        redirectAttributes.addFlashAttribute("successMessage", "Created category: " + name.trim());
        return "redirect:/admin/menu/categories";
    }

    @PostMapping("/categories/{id}/update")
    public String updateCategory(
            @PathVariable Long id,
            @RequestParam @NotBlank @Size(max = 80) String name,
            @RequestParam(defaultValue = "0") int displayOrder,
            @RequestParam(defaultValue = "false") boolean active,
            @AuthenticationPrincipal StaffPrincipal principal,
            RedirectAttributes redirectAttributes
    ) {
        menuService.updateCategory(id, name, displayOrder, active, actorId(principal));
        redirectAttributes.addFlashAttribute("successMessage", "Updated category #" + id);
        return "redirect:/admin/menu/categories";
    }

    @GetMapping
    public String items(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String search,
            Model model,
            @AuthenticationPrincipal StaffPrincipal principal
    ) {
        model.addAttribute("categories", menuService.listCategories());
        model.addAttribute("items", menuService.listItems(categoryId, search));
        model.addAttribute("selectedCategoryId", categoryId);
        model.addAttribute("search", search != null ? search : "");
        populateStaffHeader(model, principal);
        return "menu/items";
    }

    @GetMapping("/items/new")
    public String newItemForm(Model model, @AuthenticationPrincipal StaffPrincipal principal) {
        model.addAttribute("categories", menuService.listActiveCategories());
        model.addAttribute("dietaryTags", DietaryTag.values());
        model.addAttribute("item", null);
        model.addAttribute("form", new MenuItemForm(null, "", "", new BigDecimal("0.00"), DietaryTag.VEG, "", true));
        populateStaffHeader(model, principal);
        return "menu/item-form";
    }

    @GetMapping("/items/{id}/edit")
    public String editItemForm(
            @PathVariable Long id,
            Model model,
            @AuthenticationPrincipal StaffPrincipal principal
    ) {
        MenuItem item = menuService.getItem(id);
        model.addAttribute("categories", menuService.listCategories());
        model.addAttribute("dietaryTags", DietaryTag.values());
        model.addAttribute("item", item);
        model.addAttribute("form", new MenuItemForm(
                item.getCategory().getId(),
                item.getName(),
                item.getDescription() != null ? item.getDescription() : "",
                item.getBasePrice(),
                item.getDietaryTag(),
                item.getAllergenInfo() != null ? item.getAllergenInfo() : "",
                item.isAvailable()
        ));
        populateStaffHeader(model, principal);
        return "menu/item-form";
    }

    @PostMapping("/items")
    public String createItem(
            @Valid @ModelAttribute("form") MenuItemForm form,
            BindingResult bindingResult,
            @RequestParam(name = "imageFile", required = false) MultipartFile imageFile,
            @AuthenticationPrincipal StaffPrincipal principal,
            RedirectAttributes redirectAttributes
    ) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Please fill all required menu item fields with a non-negative price.");
            return "redirect:/admin/menu/items/new";
        }
        MenuItem created = menuService.createItem(toCommand(form), imageFile, actorId(principal));
        redirectAttributes.addFlashAttribute("successMessage", "Added menu item: " + created.getName());
        return "redirect:/admin/menu";
    }

    @PostMapping("/items/{id}")
    public String updateItem(
            @PathVariable Long id,
            @Valid @ModelAttribute("form") MenuItemForm form,
            BindingResult bindingResult,
            @RequestParam(name = "imageFile", required = false) MultipartFile imageFile,
            @AuthenticationPrincipal StaffPrincipal principal,
            RedirectAttributes redirectAttributes
    ) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Please fill all required menu item fields with a non-negative price.");
            return "redirect:/admin/menu/items/" + id + "/edit";
        }
        MenuItem updated = menuService.updateItem(id, toCommand(form), imageFile, actorId(principal));
        redirectAttributes.addFlashAttribute("successMessage", "Updated menu item: " + updated.getName());
        return "redirect:/admin/menu";
    }

    @PostMapping("/items/{id}/availability")
    public String toggleAvailability(
            @PathVariable Long id,
            @RequestParam boolean available,
            @AuthenticationPrincipal StaffPrincipal principal,
            RedirectAttributes redirectAttributes
    ) {
        menuService.toggleAvailability(id, available, actorId(principal));
        redirectAttributes.addFlashAttribute("successMessage", "Updated availability for item #" + id);
        return "redirect:/admin/menu";
    }

    @PostMapping("/items/{id}/archive")
    public String archiveItem(
            @PathVariable Long id,
            @AuthenticationPrincipal StaffPrincipal principal,
            RedirectAttributes redirectAttributes
    ) {
        menuService.archiveItem(id, actorId(principal));
        redirectAttributes.addFlashAttribute("successMessage", "Archived menu item #" + id);
        return "redirect:/admin/menu";
    }

    @GetMapping("/items/{id}/modifiers")
    public String modifiers(
            @PathVariable Long id,
            Model model,
            @AuthenticationPrincipal StaffPrincipal principal
    ) {
        model.addAttribute("item", menuService.getItem(id));
        model.addAttribute("modifierGroups", menuService.listModifierGroups(id));
        populateStaffHeader(model, principal);
        return "menu/modifiers";
    }

    @PostMapping("/items/{id}/modifiers/groups")
    public String addModifierGroup(
            @PathVariable Long id,
            @RequestParam @NotBlank @Size(max = 80) String name,
            @RequestParam(defaultValue = "false") boolean required,
            @RequestParam(defaultValue = "1") @Min(1) int maxSelect,
            @AuthenticationPrincipal StaffPrincipal principal,
            RedirectAttributes redirectAttributes
    ) {
        menuService.addModifierGroup(id, name, required, maxSelect, actorId(principal));
        redirectAttributes.addFlashAttribute("successMessage", "Added modifier group: " + name.trim());
        return "redirect:/admin/menu/items/" + id + "/modifiers";
    }

    @PostMapping("/modifiers/groups/{groupId}/options")
    public String addModifierOption(
            @PathVariable Long groupId,
            @RequestParam Long itemId,
            @RequestParam @NotBlank @Size(max = 80) String name,
            @RequestParam(defaultValue = "0.00") BigDecimal priceDelta,
            @AuthenticationPrincipal StaffPrincipal principal,
            RedirectAttributes redirectAttributes
    ) {
        menuService.addModifierOption(groupId, name, priceDelta, actorId(principal));
        redirectAttributes.addFlashAttribute("successMessage", "Added modifier option: " + name.trim());
        return "redirect:/admin/menu/items/" + itemId + "/modifiers";
    }

    @PostMapping("/modifiers/options/{optionId}/availability")
    public String toggleOptionAvailability(
            @PathVariable Long optionId,
            @RequestParam Long itemId,
            @RequestParam boolean available,
            @AuthenticationPrincipal StaffPrincipal principal,
            RedirectAttributes redirectAttributes
    ) {
        menuService.toggleModifierOptionAvailability(optionId, available, actorId(principal));
        redirectAttributes.addFlashAttribute("successMessage", "Updated modifier option availability.");
        return "redirect:/admin/menu/items/" + itemId + "/modifiers";
    }

    private static MenuManagementService.SaveMenuItemCommand toCommand(MenuItemForm form) {
        return new MenuManagementService.SaveMenuItemCommand(
                form.categoryId(),
                form.name(),
                form.description(),
                form.basePrice(),
                form.dietaryTag(),
                form.allergenInfo(),
                form.available()
        );
    }

    private Long actorId(StaffPrincipal principal) {
        return principal != null && principal.getStaffId() != null ? principal.getStaffId() : 1L;
    }

    private void populateStaffHeader(Model model, StaffPrincipal principal) {
        model.addAttribute("staffName", principal != null ? principal.getFullName() : "Manager");
        model.addAttribute("roleLabel", principal != null ? principal.getRole().getDisplayName() : "Admin");
    }

    public record MenuItemForm(
            @NotNull Long categoryId,
            @NotBlank @Size(max = 120) String name,
            String description,
            @NotNull @DecimalMin("0.00") BigDecimal basePrice,
            @NotNull DietaryTag dietaryTag,
            @Size(max = 255) String allergenInfo,
            boolean available
    ) {
    }
}
