package com.restoos.identity.web;

import com.restoos.identity.service.StaffPrincipal;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Staff login and role-based post-login landing controller (API-AUTH-01).
 */
@Controller
public class AuthController {

    @GetMapping("/login")
    public String loginPage() {
        return "identity/login";
    }

    @GetMapping("/post-login")
    public String postLoginRedirect(Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof StaffPrincipal principal) {
            return switch (principal.getRole()) {
                case OWNER, MANAGER -> "redirect:/admin/staff";
                case KITCHEN_STAFF -> "redirect:/kds";
                case WAITER, CASHIER -> "redirect:/waiter/tables";
            };
        }
        return "redirect:/login";
    }
}

