package com.restoos.tablemanagement;

import com.restoos.configuration.SecurityConfig;
import com.restoos.menu.domain.DietaryTag;
import com.restoos.menu.domain.MenuCategory;
import com.restoos.menu.domain.MenuItem;
import com.restoos.menu.service.MenuManagementService;
import com.restoos.menu.web.AdminMenuController;
import com.restoos.tablemanagement.domain.DiningArea;
import com.restoos.tablemanagement.domain.DiningTable;
import com.restoos.tablemanagement.domain.TableQrIdentity;
import com.restoos.tablemanagement.service.TableManagementService;
import com.restoos.tablemanagement.web.AdminTableController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {AdminTableController.class, AdminMenuController.class})
@Import(SecurityConfig.class)
@ActiveProfiles("test")
class AdminTableAndMenuWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TableManagementService tableService;

    @MockitoBean
    private MenuManagementService menuService;

    @Test
    @WithMockUser(username = "waiter1", roles = {"WAITER"})
    void nonAdminRolesAreForbiddenFromTablesAndMenuAdmin() throws Exception {
        mockMvc.perform(get("/admin/tables")).andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/menu")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "owner1", roles = {"OWNER"})
    void ownerCanRenderTablesQrAndMenuViewsAndDownloadPng() throws Exception {
        DiningArea area = new DiningArea("Main Hall", 1);
        ReflectionTestUtils.setField(area, "id", 1L);
        DiningTable table = new DiningTable("T-05", 4, area);
        ReflectionTestUtils.setField(table, "id", 5L);
        TableQrIdentity qr = new TableQrIdentity(table, "a".repeat(64), "raw-qr-token");
        ReflectionTestUtils.setField(qr, "id", 11L);

        when(tableService.listAreas()).thenReturn(List.of(area));
        when(tableService.listTables()).thenReturn(List.of(table));
        when(tableService.mapActiveQrByTableId()).thenReturn(Map.of(5L, qr));
        when(tableService.getTable(5L)).thenReturn(table);
        when(tableService.findActiveQr(5L)).thenReturn(Optional.of(qr));
        when(tableService.listQrHistory(5L)).thenReturn(List.of(qr));
        when(tableService.buildTableEntryUrl("raw-qr-token")).thenReturn("http://localhost:8080/t/raw-qr-token");
        when(tableService.generateActiveQrPng(anyLong(), anyLong())).thenReturn(new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47});

        mockMvc.perform(get("/admin/tables"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("T-05")));

        mockMvc.perform(get("/admin/tables/5/qr"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Permanent Table QR")));

        mockMvc.perform(get("/admin/tables/5/qr/download"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG));

        MenuCategory cat = new MenuCategory("Starters", 1);
        ReflectionTestUtils.setField(cat, "id", 1L);
        MenuItem item = new MenuItem(cat, "Paneer Tikka", "Smoky", new BigDecimal("340.00"), DietaryTag.VEG, null, null, true);
        ReflectionTestUtils.setField(item, "id", 10L);

        when(menuService.listCategories()).thenReturn(List.of(cat));
        when(menuService.listActiveCategories()).thenReturn(List.of(cat));
        when(menuService.listItems(any(), any())).thenReturn(List.of(item));
        when(menuService.getItem(10L)).thenReturn(item);
        when(menuService.listModifierGroups(10L)).thenReturn(List.of());

        mockMvc.perform(get("/admin/menu/categories"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Starters")));

        mockMvc.perform(get("/admin/menu"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Paneer Tikka")))
                .andExpect(content().string(containsString("340.00")));

        mockMvc.perform(get("/admin/menu/items/new")).andExpect(status().isOk());
        mockMvc.perform(get("/admin/menu/items/10/modifiers")).andExpect(status().isOk());

        mockMvc.perform(post("/admin/tables/5/qr/rotate").with(csrf()).param("reason", "Damaged"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/tables/5/qr"));
    }
}
