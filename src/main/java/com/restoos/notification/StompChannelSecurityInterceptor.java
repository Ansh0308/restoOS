package com.restoos.notification;

import com.restoos.dining.service.TableSessionService;
import com.restoos.shared.domain.DomainException;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Component;

import java.security.Principal;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Enforces STOMP CONNECT/SUBSCRIBE topic isolation and blocks client-originated SEND to /topic/*.
 */
@Component
public class StompChannelSecurityInterceptor implements ChannelInterceptor {

    private static final String TOPIC_SESSION_PREFIX = "/topic/session/";

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null || accessor.getCommand() == null) {
            return message;
        }

        StompCommand command = accessor.getCommand();
        if (command == StompCommand.SEND) {
            String destination = accessor.getDestination();
            if (destination != null && destination.startsWith("/topic/")) {
                throw DomainException.forbidden("STOMP_SEND_FORBIDDEN", "Clients may not publish directly to /topic/*");
            }
        }

        if (command == StompCommand.CONNECT) {
            boolean hasStaff = hasAnyRole(accessor.getUser(), Set.of(
                    "ROLE_OWNER", "ROLE_MANAGER", "ROLE_KITCHEN_STAFF", "ROLE_WAITER", "ROLE_CASHIER"));
            boolean hasCustomer = extractCustomerContext(accessor) != null;
            if (!hasStaff && !hasCustomer) {
                throw DomainException.unauthorized("STOMP_UNAUTHENTICATED",
                        "Valid staff authentication or active customer session cookie required");
            }
        }

        if (command == StompCommand.SUBSCRIBE) {
            String destination = accessor.getDestination();
            if (destination == null) {
                throw DomainException.forbidden("STOMP_INVALID_DESTINATION", "Subscription destination required");
            }
            authorizeSubscription(destination, accessor);
        }

        return message;
    }

    private void authorizeSubscription(String destination, StompHeaderAccessor accessor) {
        Principal user = accessor.getUser();
        if (destination.equals("/topic/kitchen")) {
            requireRole(user, Set.of("ROLE_KITCHEN_STAFF", "ROLE_MANAGER", "ROLE_OWNER"), destination);
            return;
        }
        if (destination.equals("/topic/waiter")) {
            requireRole(user, Set.of("ROLE_WAITER", "ROLE_MANAGER", "ROLE_OWNER"), destination);
            return;
        }
        if (destination.equals("/topic/owner")) {
            requireRole(user, Set.of("ROLE_OWNER", "ROLE_MANAGER"), destination);
            return;
        }
        if (destination.startsWith(TOPIC_SESSION_PREFIX)) {
            String suffix = destination.substring(TOPIC_SESSION_PREFIX.length());
            long targetSessionId;
            try {
                targetSessionId = Long.parseLong(suffix);
            } catch (NumberFormatException ex) {
                throw DomainException.forbidden("STOMP_FORBIDDEN", "Invalid session topic: " + destination);
            }
            if (hasAnyRole(user, Set.of("ROLE_OWNER", "ROLE_MANAGER"))) {
                return;
            }
            TableSessionService.CustomerSessionContext ctx = extractCustomerContext(accessor);
            if (ctx == null || !ctx.tableSessionId().equals(targetSessionId)) {
                throw DomainException.forbidden("STOMP_SESSION_ISOLATION",
                        "Not authorised to subscribe to another table session");
            }
            return;
        }
        throw DomainException.forbidden("STOMP_FORBIDDEN", "Unknown STOMP destination: " + destination);
    }

    private TableSessionService.CustomerSessionContext extractCustomerContext(StompHeaderAccessor accessor) {
        Map<String, Object> sessionAttrs = accessor.getSessionAttributes();
        if (sessionAttrs == null) {
            return null;
        }
        Object raw = sessionAttrs.get(CustomerCookieHandshakeInterceptor.ATTR_CUSTOMER_SESSION_CONTEXT);
        return raw instanceof TableSessionService.CustomerSessionContext ctx ? ctx : null;
    }

    private void requireRole(Principal user, Set<String> allowedRoles, String destination) {
        if (!hasAnyRole(user, allowedRoles)) {
            throw DomainException.forbidden("STOMP_ROLE_FORBIDDEN",
                    "Not authorised for STOMP topic " + destination);
        }
    }

    private boolean hasAnyRole(Principal user, Set<String> allowedRoles) {
        if (user instanceof Authentication auth && auth.isAuthenticated()) {
            Set<String> userRoles = auth.getAuthorities().stream()
                    .map(GrantedAuthority::getAuthority)
                    .collect(Collectors.toSet());
            return userRoles.stream().anyMatch(allowedRoles::contains);
        }
        return false;
    }
}

