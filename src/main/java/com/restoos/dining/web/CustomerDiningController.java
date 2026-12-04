package com.restoos.dining.web;

import com.restoos.dining.service.DiningProperties;
import com.restoos.dining.service.TableQrLookupContract;
import com.restoos.dining.service.TableSessionService;
import com.restoos.shared.contract.MenuReadContract;
import com.restoos.shared.contract.SessionReadContract;
import com.restoos.shared.domain.DomainException;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

/**
 * Customer QR entry, 15-min joining code entry (CUS-01), menu browsing (CUS-02/03), and blocked state (CUS-11).
 */
@Controller
public class CustomerDiningController {

    public static final String CUSTOMER_COOKIE_NAME = "RESTOOS_CSESSION";

    private final TableQrLookupContract qrLookup;
    private final TableSessionService sessionService;
    private final MenuReadContract menuReadContract;
    private final DiningProperties properties;

    public CustomerDiningController(
            TableQrLookupContract qrLookup,
            TableSessionService sessionService,
            MenuReadContract menuReadContract,
            DiningProperties properties
    ) {
        this.qrLookup = qrLookup;
        this.sessionService = sessionService;
        this.menuReadContract = menuReadContract;
        this.properties = properties;
    }

    @GetMapping("/t/{tableToken}")
    public String enterTable(
            @PathVariable String tableToken,
            @CookieValue(name = CUSTOMER_COOKIE_NAME, required = false) String customerToken,
            Model model,
            HttpServletResponse response
    ) {
        Optional<TableQrLookupContract.ResolvedTable> tableOpt = qrLookup.resolveByToken(tableToken);
        if (tableOpt.isEmpty()) {
            response.setStatus(HttpStatus.NOT_FOUND.value());
            model.addAttribute("blockTitle", "Invalid Table QR");
            model.addAttribute("blockMessage", "This QR code is not recognised or has been rotated. Please ask staff for assistance.");
            model.addAttribute("tableLabel", "Unknown Table");
            return "dining/customer-blocked";
        }

        TableQrLookupContract.ResolvedTable table = tableOpt.get();
        Optional<SessionReadContract.ActiveSessionView> activeSession =
                sessionService.findActiveSessionByTableId(table.diningTableId());

        Optional<TableSessionService.CustomerSessionContext> existingCustomer =
                sessionService.resolveActiveCustomer(customerToken);
        if (existingCustomer.isPresent()
                && activeSession.isPresent()
                && existingCustomer.get().tableSessionId().equals(activeSession.get().tableSessionId())) {
            return "redirect:/customer/menu";
        }

        if (activeSession.isEmpty()) {
            response.setStatus(HttpStatus.CONFLICT.value());
            model.addAttribute("blockTitle", "Table Not Opened Yet");
            model.addAttribute("blockMessage", "Please ask a waiter or manager to open Table " + table.tableCode() + " before ordering.");
            model.addAttribute("tableLabel", table.tableCode());
            return "dining/customer-blocked";
        }

        model.addAttribute("tableToken", tableToken);
        model.addAttribute("tableLabel", table.tableCode());
        model.addAttribute("areaName", table.areaName());
        return "dining/customer-join";
    }

    @PostMapping("/t/{tableToken}/join")
    public String joinTable(
            @PathVariable String tableToken,
            @RequestParam("joinCode") String joinCode,
            Model model,
            HttpServletResponse response
    ) {
        Optional<TableQrLookupContract.ResolvedTable> tableOpt = qrLookup.resolveByToken(tableToken);
        if (tableOpt.isEmpty()) {
            response.setStatus(HttpStatus.NOT_FOUND.value());
            model.addAttribute("blockTitle", "Invalid Table QR");
            model.addAttribute("blockMessage", "This QR code is not recognised.");
            model.addAttribute("tableLabel", "Unknown Table");
            return "dining/customer-blocked";
        }

        TableQrLookupContract.ResolvedTable table = tableOpt.get();
        try {
            TableSessionService.JoinResult result = sessionService.joinTable(table.diningTableId(), joinCode);
            ResponseCookie cookie = ResponseCookie.from(CUSTOMER_COOKIE_NAME, result.rawCookieToken())
                    .httpOnly(true)
                    .secure(properties.isSecureCookie())
                    .sameSite("Lax")
                    .path("/")
                    .maxAge(Duration.ofHours(12))
                    .build();
            response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
            return "redirect:/customer/menu";
        } catch (DomainException ex) {
            response.setStatus(ex.getStatus().value());
            model.addAttribute("tableToken", tableToken);
            model.addAttribute("tableLabel", table.tableCode());
            model.addAttribute("areaName", table.areaName());
            model.addAttribute("errorMessage", ex.getMessage());
            if ("SESSION_ALREADY_CLAIMED".equals(ex.getErrorCode()) || "NO_ACTIVE_SESSION".equals(ex.getErrorCode())) {
                model.addAttribute("blockTitle", "Table Access Restricted");
                model.addAttribute("blockMessage", ex.getMessage());
                return "dining/customer-blocked";
            }
            return "dining/customer-join";
        }
    }

    @GetMapping("/customer/menu")
    public String viewMenu(
            @CookieValue(name = CUSTOMER_COOKIE_NAME, required = false) String customerToken,
            @RequestParam(name = "vegOnly", defaultValue = "false") boolean vegOnly,
            Model model,
            HttpServletResponse response
    ) {
        Optional<TableSessionService.CustomerSessionContext> contextOpt =
                sessionService.resolveActiveCustomer(customerToken);
        if (contextOpt.isEmpty()) {
            response.setStatus(HttpStatus.UNAUTHORIZED.value());
            model.addAttribute("blockTitle", "Dining Session Closed or Revoked");
            model.addAttribute("blockMessage", "Your table session is no longer active. Please scan the table QR again or ask staff for assistance.");
            model.addAttribute("tableLabel", "Guest");
            return "dining/customer-blocked";
        }

        TableSessionService.CustomerSessionContext context = contextOpt.get();
        List<MenuReadContract.MenuItemView> items = menuReadContract.findActiveItemsByIds(List.of());
        if (vegOnly) {
            items = items.stream().filter(MenuReadContract.MenuItemView::vegetarian).toList();
        }

        model.addAttribute("tableLabel", context.tableCode());
        model.addAttribute("vegOnly", vegOnly);
        model.addAttribute("menuItems", items);
        return "dining/customer-menu";
    }

    @PostMapping("/customer/logout")
    public String logoutCustomer(Model model, HttpServletResponse response) {
        ResponseCookie cleared = ResponseCookie.from(CUSTOMER_COOKIE_NAME, "")
                .httpOnly(true)
                .secure(properties.isSecureCookie())
                .sameSite("Lax")
                .path("/")
                .maxAge(0)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cleared.toString());
        model.addAttribute("blockTitle", "Signed Out of Table");
        model.addAttribute("blockMessage", "You have left this table view. Scan the table QR again if you wish to rejoin with a valid code.");
        model.addAttribute("tableLabel", "Guest");
        return "dining/customer-blocked";
    }
}

