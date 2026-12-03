package com.restoos.service;

import com.restoos.audit.ActorType;
import com.restoos.audit.AuditService;
import com.restoos.service.domain.ServiceRequest;
import com.restoos.service.domain.ServiceRequestStatus;
import com.restoos.service.domain.ServiceRequestType;
import com.restoos.service.fixture.SyntheticOrderFixtureSource;
import com.restoos.service.repository.ServiceRequestRepository;
import com.restoos.service.service.ServiceRequestService;
import com.restoos.shared.contract.OrderContract;
import com.restoos.shared.contract.SessionReadContract;
import com.restoos.shared.domain.DomainException;
import com.restoos.shared.event.ServiceRequestEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ServiceRequestAndFixtureTest {

    @Mock
    private ServiceRequestRepository repository;

    @Mock
    private SessionReadContract sessionReadContract;

    @Mock
    private AuditService auditService;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Test
    void createsServiceRequestAndEnforcesCooldownAndBurstRateLimits() {
        ServiceRequestService service = new ServiceRequestService(
                repository, sessionReadContract, auditService, eventPublisher, 60L, 5);

        SessionReadContract.ActiveSessionView openSession =
                new SessionReadContract.ActiveSessionView(50L, 4L, "T-04", "OPEN", Instant.now());
        when(sessionReadContract.findSessionById(50L)).thenReturn(Optional.of(openSession));
        when(repository.existsByTableSessionIdAndRequestTypeAndStatusInAndCreatedAtAfter(
                eq(50L), eq(ServiceRequestType.CALL_WAITER), any(), any()))
                .thenReturn(false);
        when(repository.countByTableSessionIdAndCreatedAtAfter(eq(50L), any())).thenReturn(0L);
        when(repository.save(any(ServiceRequest.class))).thenAnswer(inv -> {
            ServiceRequest sr = inv.getArgument(0);
            ReflectionTestUtils.setField(sr, "id", 701L);
            return sr;
        });

        ServiceRequest created = service.createCustomerRequest(50L, ServiceRequestType.CALL_WAITER, "Need extra plates");
        assertThat(created.getStatus()).isEqualTo(ServiceRequestStatus.PENDING);
        assertThat(created.getTableCode()).isEqualTo("T-04");
        verify(auditService).record(eq(ActorType.CUSTOMER), eq(50L), eq("SERVICE_REQUEST_CREATED"),
                eq("ServiceRequest"), eq("701"), eq(null), any(), eq("Need extra plates"));
        verify(eventPublisher).publishEvent(any(ServiceRequestEvent.class));

        // Duplicate tap within cooldown -> 429
        when(repository.existsByTableSessionIdAndRequestTypeAndStatusInAndCreatedAtAfter(
                eq(50L), eq(ServiceRequestType.CALL_WAITER), any(), any()))
                .thenReturn(true);
        assertThatThrownBy(() -> service.createCustomerRequest(50L, ServiceRequestType.CALL_WAITER, "Again"))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> {
                    DomainException de = (DomainException) ex;
                    assertThat(de.getStatus()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
                    assertThat(de.getErrorCode()).isEqualTo("SERVICE_REQUEST_RATE_LIMITED");
                });

        // Burst limit -> 429
        when(repository.existsByTableSessionIdAndRequestTypeAndStatusInAndCreatedAtAfter(
                eq(50L), eq(ServiceRequestType.WATER_REFILL), any(), any()))
                .thenReturn(false);
        when(repository.countByTableSessionIdAndCreatedAtAfter(eq(50L), any())).thenReturn(5L);
        assertThatThrownBy(() -> service.createCustomerRequest(50L, ServiceRequestType.WATER_REFILL, null))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> {
                    DomainException de = (DomainException) ex;
                    assertThat(de.getStatus()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
                    assertThat(de.getErrorCode()).isEqualTo("SERVICE_REQUEST_BURST_LIMITED");
                });
    }

    @Test
    void syntheticOrderFixtureSourceProvidesFiveStateSnapshots() {
        SyntheticOrderFixtureSource fixtures = new SyntheticOrderFixtureSource();
        List<OrderContract.OrderView> sessionOrders = fixtures.findOrdersBySession(501L);
        assertThat(sessionOrders).hasSize(2);

        OrderContract.OrderView partial = fixtures.findOrder(1002L).orElseThrow();
        assertThat(partial.status()).isEqualTo("PREPARING");
        assertThat(partial.subtotalAmount()).isEqualByComparingTo("640.00");
        assertThat(partial.items()).extracting(OrderContract.OrderItemView::itemStatus)
                .containsExactly("READY", "PREPARING");
    }
}
