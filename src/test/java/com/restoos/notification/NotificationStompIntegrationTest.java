package com.restoos.notification;

import com.restoos.dining.service.TableSessionService;
import com.restoos.shared.domain.DomainException;
import com.restoos.shared.event.OrderPlacedEvent;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/**
 * Covers TST-RT-001 (AFTER_COMMIT STOMP suppression on rollback) and TST-RT-002 (STOMP channel isolation).
 */
@SpringBootTest
@Testcontainers
@ActiveProfiles("test")
class NotificationStompIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @MockitoBean
    private SimpMessagingTemplate messagingTemplate;

    @Autowired
    private ApplicationEventPublisher eventPublisher;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private StompChannelSecurityInterceptor securityInterceptor;

    @Test
    void rolledBackTransactionEmitsZeroStompMessagesCommittedTransactionEmits() {
        TransactionTemplate tx = new TransactionTemplate(transactionManager);
        OrderPlacedEvent rollbackEvent = new OrderPlacedEvent(901L, 55L, 4L, new BigDecimal("250.00"), Instant.now());

        tx.executeWithoutResult(status -> {
            eventPublisher.publishEvent(rollbackEvent);
            status.setRollbackOnly();
        });

        verify(messagingTemplate, never()).convertAndSend(any(String.class), any(Object.class));

        OrderPlacedEvent committedEvent = new OrderPlacedEvent(902L, 55L, 4L, new BigDecimal("350.00"), Instant.now());
        tx.executeWithoutResult(status -> eventPublisher.publishEvent(committedEvent));

        verify(messagingTemplate).convertAndSend(eq("/topic/kitchen"), any(RealtimeNotificationMessage.class));
        verify(messagingTemplate).convertAndSend(eq("/topic/owner"), any(RealtimeNotificationMessage.class));
        verify(messagingTemplate).convertAndSend(eq("/topic/session/55"), any(RealtimeNotificationMessage.class));
    }

    @Test
    void enforcesStompSessionAndRoleIsolation() {
        MessageChannel dummyChannel = mock(MessageChannel.class);
        TableSessionService.CustomerSessionContext customer10 =
                new TableSessionService.CustomerSessionContext(1L, 10L, 4L, "T-04", "OPEN");

        // Customer on session 10 can subscribe to /topic/session/10
        assertThatCode(() -> securityInterceptor.preSend(
                stompFrame(StompCommand.SUBSCRIBE, "/topic/session/10", null, customer10), dummyChannel))
                .doesNotThrowAnyException();

        // Customer on session 10 is blocked from /topic/session/99 and /topic/kitchen
        assertThatThrownBy(() -> securityInterceptor.preSend(
                stompFrame(StompCommand.SUBSCRIBE, "/topic/session/99", null, customer10), dummyChannel))
                .isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> securityInterceptor.preSend(
                stompFrame(StompCommand.SUBSCRIBE, "/topic/kitchen", null, customer10), dummyChannel))
                .isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> securityInterceptor.preSend(
                stompFrame(StompCommand.SEND, "/topic/kitchen", null, customer10), dummyChannel))
                .isInstanceOf(DomainException.class);

        // Kitchen staff can subscribe to /topic/kitchen but not /topic/owner
        UsernamePasswordAuthenticationToken kitchenAuth = new UsernamePasswordAuthenticationToken(
                "chef", "pw", List.of(new SimpleGrantedAuthority("ROLE_KITCHEN_STAFF")));
        assertThatCode(() -> securityInterceptor.preSend(
                stompFrame(StompCommand.SUBSCRIBE, "/topic/kitchen", kitchenAuth, null), dummyChannel))
                .doesNotThrowAnyException();
        assertThatThrownBy(() -> securityInterceptor.preSend(
                stompFrame(StompCommand.SUBSCRIBE, "/topic/owner", kitchenAuth, null), dummyChannel))
                .isInstanceOf(DomainException.class);
    }

    private Message<?> stompFrame(
            StompCommand command,
            String destination,
            UsernamePasswordAuthenticationToken user,
            TableSessionService.CustomerSessionContext customerContext
    ) {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(command);
        if (destination != null) {
            accessor.setDestination(destination);
        }
        if (user != null) {
            accessor.setUser(user);
        }
        Map<String, Object> attrs = new HashMap<>();
        if (customerContext != null) {
            attrs.put(CustomerCookieHandshakeInterceptor.ATTR_CUSTOMER_SESSION_CONTEXT, customerContext);
        }
        accessor.setSessionAttributes(attrs);
        return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
    }
}

