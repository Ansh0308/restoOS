package com.restoos.service;

import com.restoos.dining.service.TableSessionService;
import com.restoos.dining.web.CustomerDiningController;
import com.restoos.service.domain.ServiceRequest;
import com.restoos.service.domain.ServiceRequestType;
import com.restoos.service.service.ServiceRequestService;
import com.restoos.service.web.CustomerServiceRequestController;
import com.restoos.shared.domain.DomainException;
import com.restoos.shared.web.GlobalExceptionHandler;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = CustomerServiceRequestController.class)
@Import(GlobalExceptionHandler.class)
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
class CustomerServiceRequestWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TableSessionService sessionService;

    @MockitoBean
    private ServiceRequestService serviceRequestService;

    @Test
    void rejectsMissingCookieWith401AndCreatesOrRateLimitsWithValidCookie() throws Exception {
        when(sessionService.resolveActiveCustomer(null)).thenReturn(Optional.empty());

        mockMvc.perform(post("/api/customer/service-requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"requestType\":\"CALL_WAITER\",\"note\":\"Water please\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("CUSTOMER_SESSION_REQUIRED"));

        TableSessionService.CustomerSessionContext ctx =
                new TableSessionService.CustomerSessionContext(1L, 50L, 4L, "T-04", "OPEN");
        when(sessionService.resolveActiveCustomer("valid-cookie")).thenReturn(Optional.of(ctx));

        ServiceRequest created = ServiceRequest.create(50L, 4L, "T-04", ServiceRequestType.CALL_WAITER, "Water please");
        ReflectionTestUtils.setField(created, "id", 88L);
        ReflectionTestUtils.setField(created, "createdAt", Instant.now());
        when(serviceRequestService.createCustomerRequest(eq(50L), eq(ServiceRequestType.CALL_WAITER), eq("Water please")))
                .thenReturn(created);

        mockMvc.perform(post("/api/customer/service-requests")
                        .cookie(new Cookie(CustomerDiningController.CUSTOMER_COOKIE_NAME, "valid-cookie"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"requestType\":\"CALL_WAITER\",\"note\":\"Water please\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(88))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.tableCode").value("T-04"));

        when(serviceRequestService.createCustomerRequest(eq(50L), eq(ServiceRequestType.CALL_WAITER), eq("Again")))
                .thenThrow(new DomainException("SERVICE_REQUEST_RATE_LIMITED", HttpStatus.TOO_MANY_REQUESTS, "Please wait"));

        mockMvc.perform(post("/api/customer/service-requests")
                        .cookie(new Cookie(CustomerDiningController.CUSTOMER_COOKIE_NAME, "valid-cookie"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"requestType\":\"CALL_WAITER\",\"note\":\"Again\"}"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.errorCode").value("SERVICE_REQUEST_RATE_LIMITED"));
    }
}
