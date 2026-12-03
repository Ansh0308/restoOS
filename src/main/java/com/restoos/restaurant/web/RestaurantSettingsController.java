package com.restoos.restaurant.web;

import com.restoos.identity.service.StaffPrincipal;
import com.restoos.restaurant.domain.RestaurantProfile;
import com.restoos.restaurant.service.RestaurantProfileService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;

/**
 * Owner-only restaurant profile, currency/timezone, tax & rounding settings (OWN-19, FR-001, FR-031).
 */
@Controller
@PreAuthorize("hasRole('OWNER')")
public class RestaurantSettingsController {

    private final RestaurantProfileService profileService;

    public RestaurantSettingsController(RestaurantProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping("/admin/settings")
    public String settingsPage(Model model, @AuthenticationPrincipal StaffPrincipal principal) {
        RestaurantProfile profile = profileService.getOrCreateProfile();
        model.addAttribute("profile", profile);
        model.addAttribute("staffName", principal != null ? principal.getFullName() : "Owner");
        model.addAttribute("roleLabel", principal != null ? principal.getRole().getDisplayName() : "Owner");
        return "restaurant/settings";
    }

    @PostMapping("/admin/settings")
    public String updateSettingsForm(
            @Valid @ModelAttribute SettingsRequest form,
            @AuthenticationPrincipal StaffPrincipal principal,
            RedirectAttributes redirectAttributes
    ) {
        profileService.updateProfile(form.toCommand(), principal != null ? principal.getStaffId() : null);
        redirectAttributes.addFlashAttribute("successMessage", "Restaurant settings saved.");
        return "redirect:/admin/settings";
    }

    @GetMapping("/api/admin/settings")
    @ResponseBody
    public ResponseEntity<RestaurantProfile> getSettingsApi() {
        return ResponseEntity.ok(profileService.getOrCreateProfile());
    }

    @PutMapping("/api/admin/settings")
    @ResponseBody
    public ResponseEntity<RestaurantProfile> updateSettingsApi(
            @Valid @RequestBody SettingsRequest request,
            @AuthenticationPrincipal StaffPrincipal principal
    ) {
        RestaurantProfile updated = profileService.updateProfile(
                request.toCommand(),
                principal != null ? principal.getStaffId() : null
        );
        return ResponseEntity.ok(updated);
    }

    public record SettingsRequest(
            @NotBlank @Size(max = 120) String name,
            @Size(max = 180) String tagline,
            @Size(max = 255) String address,
            @Size(max = 32) String phone,
            @Size(max = 32) String gstNumber,
            @NotBlank @Size(min = 3, max = 3) String currency,
            @NotBlank @Size(max = 64) String timezone,
            boolean taxInclusive,
            @NotBlank String taxConfigJson,
            @NotNull @DecimalMin("0.00") BigDecimal serviceChargeRate,
            @NotBlank String roundingMode
    ) {
        public RestaurantProfileService.UpdateRestaurantSettingsCommand toCommand() {
            return new RestaurantProfileService.UpdateRestaurantSettingsCommand(
                    name, tagline, address, phone, gstNumber,
                    currency, timezone, taxInclusive, taxConfigJson,
                    serviceChargeRate, roundingMode
            );
        }
    }
}

