package com.restoos.dining.web;

import com.restoos.dining.domain.TableSession;
import com.restoos.dining.service.TableSessionService;
import com.restoos.shared.domain.DomainException;
import com.restoos.tablemanagement.domain.DiningTable;
import com.restoos.tablemanagement.service.TableManagementService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Staff TableSession management dashboard (WTR-07) and REST endpoints for open/regenerate/recover/close.
 */
@Controller
public class StaffDiningSessionController {

    private final TableSessionService sessionService;
    private final TableManagementService tableManagementService;

    public StaffDiningSessionController(
            TableSessionService sessionService,
            TableManagementService tableManagementService
    ) {
        this.sessionService = sessionService;
        this.tableManagementService = tableManagementService;
    }

    @GetMapping("/waiter/tables")
    public String waiterTables(Model model) {
        List<TableSession> activeSessions = sessionService.listActiveSessions();
        Map<Long, TableSession> sessionByTableId = activeSessions.stream()
                .collect(Collectors.toMap(TableSession::getDiningTableId, Function.identity(), (a, b) -> a));
        List<DiningTable> tables = tableManagementService.listTables().stream()
                .filter(DiningTable::isActive)
                .toList();

        model.addAttribute("tables", tables);
        model.addAttribute("sessionByTableId", sessionByTableId);
        model.addAttribute("activeSessions", activeSessions);
        model.addAttribute("staffName", "Floor Staff");
        return "dining/waiter-tables";
    }

    @PostMapping("/waiter/tables/open")
    public String openSessionFromUi(
            @RequestParam Long diningTableId,
            @RequestParam String tableCode,
            RedirectAttributes redirectAttributes
    ) {
        try {
            TableSessionService.OpenedSessionResult result =
                    sessionService.openSession(diningTableId, tableCode, 1L);
            redirectAttributes.addFlashAttribute("joinCodeBanner",
                    "Table " + tableCode + " opened! 15-min Joining Code: " + result.rawJoinCode());
        } catch (DomainException ex) {
            redirectAttributes.addFlashAttribute("errorBanner", ex.getMessage());
        }
        return "redirect:/waiter/tables";
    }

    @PostMapping("/waiter/tables/{tableSessionId}/regenerate")
    public String regenerateCodeFromUi(
            @PathVariable Long tableSessionId,
            RedirectAttributes redirectAttributes
    ) {
        try {
            TableSessionService.OpenedSessionResult result = sessionService.regenerateJoinCode(tableSessionId, 1L);
            redirectAttributes.addFlashAttribute("joinCodeBanner",
                    "New 15-min Joining Code for " + result.session().getTableCode() + ": " + result.rawJoinCode());
        } catch (DomainException ex) {
            redirectAttributes.addFlashAttribute("errorBanner", ex.getMessage());
        }
        return "redirect:/waiter/tables";
    }

    @PostMapping("/waiter/tables/{tableSessionId}/recover")
    public String recoverFromUi(
            @PathVariable Long tableSessionId,
            RedirectAttributes redirectAttributes
    ) {
        try {
            TableSessionService.OpenedSessionResult result =
                    sessionService.recoverCustomerSession(tableSessionId, 1L, "Waiter device transfer");
            redirectAttributes.addFlashAttribute("joinCodeBanner",
                    "Previous customer revoked for " + result.session().getTableCode()
                            + ". New Joining Code: " + result.rawJoinCode());
        } catch (DomainException ex) {
            redirectAttributes.addFlashAttribute("errorBanner", ex.getMessage());
        }
        return "redirect:/waiter/tables";
    }

    @PostMapping("/waiter/tables/{tableSessionId}/close")
    public String closeFromUi(
            @PathVariable Long tableSessionId,
            RedirectAttributes redirectAttributes
    ) {
        try {
            TableSession closed = sessionService.closeSession(tableSessionId, 1L, true);
            redirectAttributes.addFlashAttribute("joinCodeBanner",
                    "Table " + closed.getTableCode() + " session closed.");
        } catch (DomainException ex) {
            redirectAttributes.addFlashAttribute("errorBanner", ex.getMessage());
        }
        return "redirect:/waiter/tables";
    }

    @PostMapping("/api/staff/sessions/open")
    @ResponseBody
    public ResponseEntity<SessionCodeResponse> openSession(@Valid @RequestBody OpenSessionRequest request) {
        TableSessionService.OpenedSessionResult result = sessionService.openSession(
                request.diningTableId(), request.tableCode(), request.staffId());
        return ResponseEntity.ok(new SessionCodeResponse(
                result.session().getId(),
                result.session().getTableCode(),
                result.session().getStatus().name(),
                result.rawJoinCode(),
                result.session().getJoinCodeExpiresAt()
        ));
    }

    @PostMapping("/api/staff/sessions/{tableSessionId}/regenerate-code")
    @ResponseBody
    public ResponseEntity<SessionCodeResponse> regenerateCode(
            @PathVariable Long tableSessionId,
            @RequestBody(required = false) StaffActionRequest request
    ) {
        Long staffId = request != null && request.staffId() != null ? request.staffId() : 1L;
        TableSessionService.OpenedSessionResult result = sessionService.regenerateJoinCode(tableSessionId, staffId);
        return ResponseEntity.ok(new SessionCodeResponse(
                result.session().getId(),
                result.session().getTableCode(),
                result.session().getStatus().name(),
                result.rawJoinCode(),
                result.session().getJoinCodeExpiresAt()
        ));
    }

    @PostMapping("/api/staff/sessions/{tableSessionId}/recover")
    @ResponseBody
    public ResponseEntity<SessionCodeResponse> recoverCustomerSession(
            @PathVariable Long tableSessionId,
            @RequestBody(required = false) StaffActionRequest request
    ) {
        Long staffId = request != null && request.staffId() != null ? request.staffId() : 1L;
        String reason = request != null ? request.reason() : "STAFF_RECOVERY";
        TableSessionService.OpenedSessionResult result =
                sessionService.recoverCustomerSession(tableSessionId, staffId, reason);
        return ResponseEntity.ok(new SessionCodeResponse(
                result.session().getId(),
                result.session().getTableCode(),
                result.session().getStatus().name(),
                result.rawJoinCode(),
                result.session().getJoinCodeExpiresAt()
        ));
    }

    @PostMapping("/api/staff/sessions/{tableSessionId}/close")
    @ResponseBody
    public ResponseEntity<SessionClosedResponse> closeSession(
            @PathVariable Long tableSessionId,
            @RequestBody(required = false) CloseSessionRequest request
    ) {
        Long staffId = request != null && request.staffId() != null ? request.staffId() : 1L;
        boolean readyToClose = request == null || request.allOrdersResolvedAndBillSettled();
        TableSession closed = sessionService.closeSession(tableSessionId, staffId, readyToClose);
        return ResponseEntity.ok(new SessionClosedResponse(
                closed.getId(), closed.getTableCode(), closed.getStatus().name(), closed.getClosedAt()));
    }

    public record OpenSessionRequest(
            @NotNull Long diningTableId,
            @NotBlank String tableCode,
            @NotNull Long staffId
    ) {
    }

    public record StaffActionRequest(Long staffId, String reason) {
    }

    public record CloseSessionRequest(Long staffId, boolean allOrdersResolvedAndBillSettled) {
    }

    public record SessionCodeResponse(
            Long tableSessionId,
            String tableCode,
            String status,
            String joinCode,
            Instant joinCodeExpiresAt
    ) {
    }

    public record SessionClosedResponse(
            Long tableSessionId,
            String tableCode,
            String status,
            Instant closedAt
    ) {
    }
}

