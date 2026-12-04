package com.restoos.ui;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.stereotype.Controller;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * TST-UI-FRAG-001: Verifies Concept A tokens, role-specific Thymeleaf layouts,
 * reusable status/modal/connectivity fragments, icons, and STOMP client skeleton.
 */
@WebMvcTest(controllers = UiFoundationFragmentTest.UiPreviewTestController.class)
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
@Import(UiFoundationFragmentTest.UiPreviewTestController.class)
class UiFoundationFragmentTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void roleLayoutsRenderWith200AndAccessibleStructure() throws Exception {
        mockMvc.perform(get("/test-ui/customer"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("restoos-light-surface")))
                .andExpect(content().string(containsString("Skip to main content")))
                .andExpect(content().string(containsString("The Urban Fork")))
                .andExpect(content().string(containsString("Table 05")))
                .andExpect(content().string(containsString("/css/tokens.css")))
                .andExpect(content().string(containsString("/js/stomp-client.js")));

        mockMvc.perform(get("/test-ui/kds"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-bs-theme=\"light\"")))
                .andExpect(content().string(containsString("restoos-kds-surface")))
                .andExpect(content().string(containsString("/css/kds.css")))
                .andExpect(content().string(containsString("Kitchen Display System")));

        mockMvc.perform(get("/test-ui/waiter"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Waiter Floor")))
                .andExpect(content().string(containsString("Ready to Collect")));

        mockMvc.perform(get("/test-ui/admin"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Operations Dashboard")))
                .andExpect(content().string(containsString("Audit History")))
                .andExpect(content().string(containsString("/css/print.css")));
    }

    @Test
    void fragmentsRenderFiveStateBadgesModalsAndConnectivityBanners() throws Exception {
        mockMvc.perform(get("/test-ui/fragments"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Placed")))
                .andExpect(content().string(containsString("Accepted")))
                .andExpect(content().string(containsString("Preparing")))
                .andExpect(content().string(containsString("Ready")))
                .andExpect(content().string(containsString("Served")))
                .andExpect(content().string(containsString("Rejected")))
                .andExpect(content().string(containsString("Cancelled")))
                .andExpect(content().string(containsString("Reconciliation Required")))
                .andExpect(content().string(containsString("Live updates connected")))
                .andExpect(content().string(containsString("Connection lost. Reconnecting to keep your order updated...")))
                .andExpect(content().string(containsString("revokeQrModal")))
                .andExpect(content().string(not(containsString("OUT_FOR_DELIVERY"))))
                .andExpect(content().string(not(containsString("ON_HOLD"))));
    }

    @Test
    void staticDesignTokensCssJsAndSvgAssetsServeWith200() throws Exception {
        mockMvc.perform(get("/css/tokens.css"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("#142D27")))
                .andExpect(content().string(containsString("#16836D")))
                .andExpect(content().string(containsString("#F7F6F2")))
                .andExpect(content().string(containsString("#C28B48")))
                .andExpect(content().string(containsString("#18221F")))
                .andExpect(content().string(containsString("#6B7B75")))
                .andExpect(content().string(containsString("#0F1E1A")));

        mockMvc.perform(get("/css/bootstrap-overrides.css")).andExpect(status().isOk());
        mockMvc.perform(get("/css/base.css")).andExpect(status().isOk());
        mockMvc.perform(get("/css/kds.css")).andExpect(status().isOk());
        mockMvc.perform(get("/css/print.css")).andExpect(status().isOk());
        mockMvc.perform(get("/js/stomp-client.js"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("RestoOsStompClient")));
        mockMvc.perform(get("/js/ui-core.js")).andExpect(status().isOk());
        mockMvc.perform(get("/icons/bootstrap-icons.svg")).andExpect(status().isOk());
        mockMvc.perform(get("/icons/logo-concept-1-monogram.svg")).andExpect(status().isOk());
        mockMvc.perform(get("/icons/logo-concept-1-dark-bg.svg")).andExpect(status().isOk());
        mockMvc.perform(get("/icons/logo-concept-1-monochrome.svg")).andExpect(status().isOk());
        mockMvc.perform(get("/icons/logo-concept-1-favicon.svg")).andExpect(status().isOk());
    }

    @Controller
    static class UiPreviewTestController {
        @GetMapping("/test-ui/customer")
        String customer() {
            return "test-ui/customer";
        }

        @GetMapping("/test-ui/kds")
        String kds() {
            return "test-ui/kds";
        }

        @GetMapping("/test-ui/waiter")
        String waiter() {
            return "test-ui/waiter";
        }

        @GetMapping("/test-ui/admin")
        String admin() {
            return "test-ui/admin";
        }

        @GetMapping("/test-ui/fragments")
        String fragments() {
            return "test-ui/fragments";
        }
    }
}
