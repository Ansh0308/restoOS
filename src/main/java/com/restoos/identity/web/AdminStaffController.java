package com.restoos.identity.web;

import com.restoos.identity.domain.StaffRole;
import com.restoos.identity.domain.StaffUser;
import com.restoos.identity.service.StaffPrincipal;
import com.restoos.identity.service.StaffUserService;
import jakarta.validation.Valid;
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
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Owner/Manager staff account management (OWN-09) and role permissions reference (OWN-10).
 */
@Controller
@RequestMapping("/admin")
@PreAuthorize("hasAnyRole('OWNER', 'MANAGER')")
public class AdminStaffController {

    private final StaffUserService staffUserService;

    public AdminStaffController(StaffUserService staffUserService) {
        this.staffUserService = staffUserService;
    }

    @GetMapping("/staff")
    public String staffList(Model model, @AuthenticationPrincipal StaffPrincipal principal) {
        model.addAttribute("staffUsers", staffUserService.listAll());
        model.addAttribute("roles", StaffRole.values());
        if (!model.containsAttribute("createForm")) {
            model.addAttribute("createForm", new CreateStaffForm("", "", "", StaffRole.WAITER));
        }
        populateStaffHeader(model, principal);
        return "identity/staff-list";
    }

    @PostMapping("/staff")
    public String createStaff(
            @Valid @ModelAttribute("createForm") CreateStaffForm form,
            BindingResult bindingResult,
            @AuthenticationPrincipal StaffPrincipal principal,
            RedirectAttributes redirectAttributes
    ) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Please provide valid staff details and password (min 8 chars).");
            return "redirect:/admin/staff";
        }
        StaffUser created = staffUserService.createStaff(
                form.username(), form.fullName(), form.password(), form.role(), principal);
        redirectAttributes.addFlashAttribute("successMessage",
                "Created staff account: " + created.getUsername() + " (" + created.getRole().getDisplayName() + ")");
        return "redirect:/admin/staff";
    }

    @PostMapping("/staff/{id}/update")
    public String updateStaff(
            @PathVariable Long id,
            @RequestParam String fullName,
            @RequestParam StaffRole role,
            @RequestParam(defaultValue = "false") boolean active,
            @RequestParam(required = false) String newPassword,
            @AuthenticationPrincipal StaffPrincipal principal,
            RedirectAttributes redirectAttributes
    ) {
        staffUserService.updateStaff(id, fullName, role, active, newPassword, principal);
        redirectAttributes.addFlashAttribute("successMessage", "Updated staff account #" + id);
        return "redirect:/admin/staff";
    }

    @GetMapping("/roles")
    public String rolesOverview(Model model, @AuthenticationPrincipal StaffPrincipal principal) {
        model.addAttribute("roles", StaffRole.values());
        populateStaffHeader(model, principal);
        return "identity/roles";
    }

    private void populateStaffHeader(Model model, StaffPrincipal principal) {
        model.addAttribute("staffName", principal != null ? principal.getFullName() : "Manager");
        model.addAttribute("roleLabel", principal != null ? principal.getRole().getDisplayName() : "Admin");
    }

    public record CreateStaffForm(
            @NotBlank @Size(min = 3, max = 60) String username,
            @NotBlank @Size(max = 120) String fullName,
            @NotBlank @Size(min = 8, max = 100) String password,
            @NotNull StaffRole role
    ) {
    }
}

