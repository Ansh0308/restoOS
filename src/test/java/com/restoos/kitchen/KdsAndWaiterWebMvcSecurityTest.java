package com.restoos.kitchen;

import com.restoos.configuration.SecurityConfig;
import com.restoos.identity.domain.StaffRole;
import com.restoos.identity.domain.StaffUser;
import com.restoos.identity.service.StaffPrincipal;
import com.restoos.kitchen.service.KdsService;
import com.restoos.kitchen.web.KdsController;
import com.restoos.service.domain.DeliveryClaim;
import com.restoos.service.service.DeliveryClaimService;
import com.restoos.service.service.ServiceRequestService;
import com.restoos.service.web.WaiterController;
import com.restoos.shared.domain.DomainException;
import com.restoos.shared.web.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * RBAC, Dark KDS template rendering (KIT-01..08), Generalised Waiter rendering (WTR-01..06),
 * and 401/403/409 WebMvc contract verification.
 */
@WebMvcTest(controllers = {KdsController.class, WaiterController.class})
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
@ActiveProfiles("test")
class KdsAndWaiterWebMvcSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private KdsService kdsService;

    @MockitoBean
    private DeliveryClaimService deliveryClaimService;

    @MockitoBean
    private ServiceRequestService serviceRequestService;

    @Test
    void enforcesRbacAndAuthBoundariesOnKdsAndWaiterApis() throws Exception {
        // Unauthenticated API calls -> 401 Unauthorized
        mockMvc.perform(get("/api/kds/board")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/waiter/state")).andExpect(status().isUnauthorized());

        StaffPrincipal waiter = staffPrincipal(11L, "waiter1", "Arjun Waiter", StaffRole.WAITER);
        StaffPrincipal kitchen = staffPrincipal(12L, "chef1", "Chef Kabir", StaffRole.KITCHEN_STAFF);

        // Waiter cannot access KDS; Kitchen cannot access Waiter floor APIs
        mockMvc.perform(get("/kds").with(user(waiter))).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/kds/board").with(user(waiter))).andExpect(status().isForbidden());
        mockMvc.perform(get("/waiter/ready").with(user(kitchen))).andExpect(status().isForbidden());
        mockMvc.perform(post("/api/waiter/orders/1/collect").with(user(kitchen)).with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    void rendersDarkKdsWithoutFinancialDataOrServedButton() throws Exception {
        KdsService.KdsItemView readyItem = new KdsService.KdsItemView(
                201L, "Paneer Tikka", 2, "READY", "Less oil", 0L, false, "Arjun Waiter");
        KdsService.KdsTicketView readyTicket = new KdsService.KdsTicketView(
                100L, UUID.randomUUID(), "ORD-9001", 50L, 5L, "T-05",
                "READY", null, Instant.now().minusSeconds(120), Instant.now().minusSeconds(90),
                1L, false, true, List.of(readyItem), List.of());
        KdsService.KdsBoardSnapshot snapshot = new KdsService.KdsBoardSnapshot(
                List.of(), List.of(), List.of(readyTicket), Instant.now());
        when(kdsService.getBoardSnapshot()).thenReturn(snapshot);

        StaffPrincipal kitchen = staffPrincipal(12L, "chef1", "Chef Kabir", StaffRole.KITCHEN_STAFF);

        mockMvc.perform(get("/kds").with(user(kitchen)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("restoos-kds-surface")))
                .andExpect(content().string(containsString("ORD-9001")))
                .andExpect(content().string(containsString("Being collected by Arjun Waiter")))
                .andExpect(content().string(not(containsString("Mark Served"))));
    }

    @Test
    void rendersGeneralisedWaiterViewsAndPropagates409Conflict() throws Exception {
        DeliveryClaimService.WaiterDashboardSnapshot snapshot =
                new DeliveryClaimService.WaiterDashboardSnapshot(
                        new DeliveryClaimService.WaiterSummaryCounters(1, 1, 1, 1),
                        List.of(new DeliveryClaimService.WaiterTableCardView(
                                50L, "T-05", "OPEN", 1, 1, 1, "UNPAID", Instant.now())),
                        List.of(new DeliveryClaimService.WaiterReadyOrderView(
                                100L, "ORD-9001", 50L, "T-05", "READY", Instant.now(), 1,
                                List.of(new DeliveryClaimService.WaiterReadyItemView(
                                        201L, "Paneer Tikka", 2, null, 0L, null, null, null, true)))),
                        List.of(new DeliveryClaimService.WaiterClaimView(
                                301L, UUID.randomUUID(), 100L, "ORD-9001", 50L, "T-05",
                                11L, "Arjun Waiter", "CLAIMED", Instant.now(), 0L,
                                List.of(new DeliveryClaimService.WaiterClaimItemView(
                                        401L, 201L, "Paneer Tikka", 2, "CLAIMED", 0L)))),
                        List.of(),
                        List.of(new DeliveryClaimService.WaiterCallView(
                                501L, UUID.randomUUID(), 50L, "T-05",
                                "CALL_WAITER", "Extra plates", "PENDING", null, Instant.now(), 0L)),
                        Instant.now()
                );

        when(deliveryClaimService.getDashboardSnapshot(11L)).thenReturn(snapshot);

        StaffPrincipal waiter = staffPrincipal(11L, "waiter1", "Arjun Waiter", StaffRole.WAITER);

        mockMvc.perform(get("/waiter").with(user(waiter)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Generalised Waiter Dashboard")))
                .andExpect(content().string(containsString("Table T-05")));

        mockMvc.perform(get("/waiter/ready").with(user(waiter)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Collect Order")));

        mockMvc.perform(get("/waiter/claims").with(user(waiter)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Confirm Served")))
                .andExpect(content().string(containsString("Release Claim")));

        mockMvc.perform(get("/waiter/calls").with(user(waiter)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Acknowledge")))
                .andExpect(content().string(containsString("Extra plates")));

        // Waiter cannot call manager-only reassign endpoint -> 403
        mockMvc.perform(post("/api/waiter/claims/301/reassign")
                        .with(user(waiter))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetWaiterId\":15}"))
                .andExpect(status().isForbidden());

        // Concurrent claim collision returns 409 Conflict
        when(deliveryClaimService.collectOrderOrItems(anyLong(), any(), anyLong(), any()))
                .thenThrow(DomainException.conflict("ITEM_ALREADY_CLAIMED", "Already claimed by another waiter"));

        mockMvc.perform(post("/api/waiter/orders/100/collect")
                        .with(user(waiter))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderItemIds\":[201]}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("ITEM_ALREADY_CLAIMED"));

        // Claiming returns 201 Created
        DeliveryClaim createdClaim = DeliveryClaim.create(
                100L, 50L, 5L, 11L, "Arjun Waiter", List.of(201L), Instant.now());
        ReflectionTestUtils.setField(createdClaim, "id", 302L);
        doReturn(createdClaim).when(deliveryClaimService)
                .collectOrderOrItems(100L, List.of(201L), 11L, "Arjun Waiter");

        mockMvc.perform(post("/api/waiter/orders/100/collect")
                        .with(user(waiter))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderItemIds\":[201]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.claimId").value(302))
                .andExpect(jsonPath("$.waiterName").value("Arjun Waiter"));
    }

    private StaffPrincipal staffPrincipal(Long id, String username, String fullName, StaffRole role) {
        StaffUser user = new StaffUser(username, fullName, "$2a$10$dummy", role);
        ReflectionTestUtils.setField(user, "id", id);
        return new StaffPrincipal(user);
    }
}
