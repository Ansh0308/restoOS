package com.restoos.tablemanagement.web;

import com.restoos.identity.service.StaffPrincipal;
import com.restoos.tablemanagement.domain.DiningTable;
import com.restoos.tablemanagement.domain.TableQrIdentity;
import com.restoos.tablemanagement.service.TableManagementService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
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

import java.util.Optional;

/**
 * Owner/Manager table configuration (OWN-07) and ZXing QR management (OWN-08).
 */
@Controller
@RequestMapping("/admin/tables")
@PreAuthorize("hasAnyRole('OWNER', 'MANAGER')")
public class AdminTableController {

    private final TableManagementService tableService;

    public AdminTableController(TableManagementService tableService) {
        this.tableService = tableService;
    }

    @GetMapping
    public String listTables(Model model, @AuthenticationPrincipal StaffPrincipal principal) {
        model.addAttribute("areas", tableService.listAreas());
        model.addAttribute("tables", tableService.listTables());
        model.addAttribute("activeQrMap", tableService.mapActiveQrByTableId());
        if (!model.containsAttribute("createTableForm")) {
            model.addAttribute("createTableForm", new CreateTableForm("", 4, null));
        }
        populateStaffHeader(model, principal);
        return "tablemanagement/tables";
    }

    @PostMapping("/areas")
    public String createArea(
            @RequestParam @NotBlank @Size(max = 80) String name,
            @RequestParam(defaultValue = "0") int displayOrder,
            @AuthenticationPrincipal StaffPrincipal principal,
            RedirectAttributes redirectAttributes
    ) {
        tableService.createArea(name, displayOrder, actorId(principal));
        redirectAttributes.addFlashAttribute("successMessage", "Added dining area: " + name.trim());
        return "redirect:/admin/tables";
    }

    @PostMapping
    public String createTable(
            @Valid @ModelAttribute("createTableForm") CreateTableForm form,
            BindingResult bindingResult,
            @AuthenticationPrincipal StaffPrincipal principal,
            RedirectAttributes redirectAttributes
    ) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Provide a valid table code and capacity >= 1.");
            return "redirect:/admin/tables";
        }
        DiningTable created = tableService.createTable(
                form.tableCode(), form.capacity(), form.areaId(), actorId(principal));
        redirectAttributes.addFlashAttribute("successMessage", "Created table " + created.getTableCode() + " with active QR.");
        return "redirect:/admin/tables";
    }

    @PostMapping("/{id}/update")
    public String updateTable(
            @PathVariable Long id,
            @RequestParam @Min(1) int capacity,
            @RequestParam(required = false) Long areaId,
            @RequestParam(defaultValue = "false") boolean active,
            @AuthenticationPrincipal StaffPrincipal principal,
            RedirectAttributes redirectAttributes
    ) {
        tableService.updateTable(id, capacity, areaId, active, actorId(principal));
        redirectAttributes.addFlashAttribute("successMessage", "Updated table #" + id);
        return "redirect:/admin/tables";
    }

    @GetMapping("/{id}/qr")
    public String viewTableQr(
            @PathVariable Long id,
            Model model,
            @AuthenticationPrincipal StaffPrincipal principal
    ) {
        DiningTable table = tableService.getTable(id);
        Optional<TableQrIdentity> activeQr = tableService.findActiveQr(id);
        model.addAttribute("table", table);
        model.addAttribute("activeQr", activeQr.orElse(null));
        model.addAttribute("qrEntryUrl", activeQr.map(q -> tableService.buildTableEntryUrl(q.getQrToken())).orElse(null));
        model.addAttribute("qrHistory", tableService.listQrHistory(id));
        populateStaffHeader(model, principal);
        return "tablemanagement/table-qr";
    }

    @GetMapping("/{id}/qr/download")
    public ResponseEntity<byte[]> downloadQrPng(
            @PathVariable Long id,
            @AuthenticationPrincipal StaffPrincipal principal
    ) {
        DiningTable table = tableService.getTable(id);
        byte[] png = tableService.generateActiveQrPng(id, actorId(principal));
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"table-" + table.getTableCode().toLowerCase() + "-qr.png\"")
                .body(png);
    }

    @GetMapping("/{id}/qr/preview")
    public ResponseEntity<byte[]> previewQrPng(
            @PathVariable Long id,
            @AuthenticationPrincipal StaffPrincipal principal
    ) {
        byte[] png = tableService.generateActiveQrPng(id, actorId(principal));
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .body(png);
    }

    @PostMapping("/{id}/qr/rotate")
    public String rotateQr(
            @PathVariable Long id,
            @RequestParam(required = false) String reason,
            @AuthenticationPrincipal StaffPrincipal principal,
            RedirectAttributes redirectAttributes
    ) {
        tableService.rotateQr(id, actorId(principal), reason);
        redirectAttributes.addFlashAttribute("successMessage", "Previous QR revoked and new permanent QR generated.");
        return "redirect:/admin/tables/" + id + "/qr";
    }

    @PostMapping("/{id}/qr/revoke")
    public String revokeQr(
            @PathVariable Long id,
            @RequestParam(required = false) String reason,
            @AuthenticationPrincipal StaffPrincipal principal,
            RedirectAttributes redirectAttributes
    ) {
        tableService.revokeQr(id, actorId(principal), reason);
        redirectAttributes.addFlashAttribute("successMessage", "Active QR revoked.");
        return "redirect:/admin/tables/" + id + "/qr";
    }

    private Long actorId(StaffPrincipal principal) {
        return principal != null && principal.getStaffId() != null ? principal.getStaffId() : 1L;
    }

    private void populateStaffHeader(Model model, StaffPrincipal principal) {
        model.addAttribute("staffName", principal != null ? principal.getFullName() : "Manager");
        model.addAttribute("roleLabel", principal != null ? principal.getRole().getDisplayName() : "Admin");
    }

    public record CreateTableForm(
            @NotBlank @Size(max = 20) String tableCode,
            @Min(1) int capacity,
            Long areaId
    ) {
    }
}
