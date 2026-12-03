package com.restoos.audit.web;

import com.restoos.audit.ActorType;
import com.restoos.audit.AuditQueryService;
import com.restoos.identity.service.StaffPrincipal;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Owner/Manager immutable Audit History UI (OWN-18, FR-026).
 */
@Controller
@RequestMapping("/admin/audit")
@PreAuthorize("hasAnyRole('OWNER', 'MANAGER')")
public class AdminAuditController {

    private final AuditQueryService auditQueryService;

    public AdminAuditController(AuditQueryService auditQueryService) {
        this.auditQueryService = auditQueryService;
    }

    @GetMapping
    public String auditHistory(
            @RequestParam(required = false) String entityType,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) ActorType actorType,
            @RequestParam(defaultValue = "0") int page,
            Model model,
            @AuthenticationPrincipal StaffPrincipal principal
    ) {
        AuditQueryService.AuditPage result = auditQueryService.search(entityType, action, actorType, page, 20);
        model.addAttribute("auditPage", result);
        model.addAttribute("actorTypes", ActorType.values());
        model.addAttribute("selectedEntityType", entityType != null ? entityType : "");
        model.addAttribute("selectedAction", action != null ? action : "");
        model.addAttribute("selectedActorType", actorType);
        model.addAttribute("staffName", principal != null ? principal.getFullName() : "Manager");
        model.addAttribute("roleLabel", principal != null ? principal.getRole().getDisplayName() : "Admin");
        return "audit/history";
    }
}
