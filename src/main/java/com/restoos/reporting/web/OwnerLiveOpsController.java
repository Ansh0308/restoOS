package com.restoos.reporting.web;

import com.restoos.identity.service.StaffPrincipal;
import com.restoos.reporting.service.LiveOpsService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.Map;

/**
 * Owner/Manager Live Operations Dashboard (OWN-02, FR-022).
 */
@Controller
@PreAuthorize("hasAnyRole('OWNER', 'MANAGER')")
public class OwnerLiveOpsController {

    private final LiveOpsService liveOpsService;

    public OwnerLiveOpsController(LiveOpsService liveOpsService) {
        this.liveOpsService = liveOpsService;
    }

    @GetMapping("/admin/live")
    public String liveOpsPage(Model model, @AuthenticationPrincipal StaffPrincipal principal) {
        model.addAttribute("snapshot", liveOpsService.getSnapshot());
        model.addAttribute("staffName", principal != null ? principal.getFullName() : "Owner");
        model.addAttribute("roleLabel", principal != null ? principal.getRole().getDisplayName() : "Operations");
        return "reporting/live-ops";
    }

    @GetMapping("/api/admin/live")
    @ResponseBody
    public ResponseEntity<LiveOpsSummaryResponse> liveOpsApi() {
        LiveOpsService.LiveOpsSnapshot snapshot = liveOpsService.getSnapshot();
        return ResponseEntity.ok(new LiveOpsSummaryResponse(
                snapshot.activeTableSessionsCount(),
                snapshot.orderStateCounts(),
                snapshot.pendingWaiterCallsCount(),
                snapshot.openBillsCount()
        ));
    }

    public record LiveOpsSummaryResponse(
            int activeTableSessionsCount,
            Map<String, Long> orderStateCounts,
            int pendingWaiterCallsCount,
            int openBillsCount
    ) {
    }
}

