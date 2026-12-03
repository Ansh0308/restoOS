package com.restoos.notification;

import com.restoos.dining.service.TableSessionService;
import com.restoos.dining.web.CustomerDiningController;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.Map;

/**
 * Captures the customer's HttpOnly RESTOOS_CSESSION cookie during the WebSocket HTTP handshake
 * so STOMP ChannelInterceptor can authorise /topic/session/{id} subscriptions without exposing tokens to JS.
 */
@Component
public class CustomerCookieHandshakeInterceptor implements HandshakeInterceptor {

    public static final String ATTR_CUSTOMER_SESSION_CONTEXT = "RESTOOS_CUSTOMER_CTX";

    private final TableSessionService tableSessionService;

    public CustomerCookieHandshakeInterceptor(TableSessionService tableSessionService) {
        this.tableSessionService = tableSessionService;
    }

    @Override
    public boolean beforeHandshake(
            ServerHttpRequest request,
            ServerHttpResponse response,
            WebSocketHandler wsHandler,
            Map<String, Object> attributes
    ) {
        if (request instanceof ServletServerHttpRequest servletRequest) {
            HttpServletRequest httpReq = servletRequest.getServletRequest();
            Cookie[] cookies = httpReq.getCookies();
            if (cookies != null) {
                for (Cookie cookie : cookies) {
                    if (CustomerDiningController.CUSTOMER_COOKIE_NAME.equals(cookie.getName())) {
                        tableSessionService.resolveActiveCustomer(cookie.getValue())
                                .ifPresent(ctx -> attributes.put(ATTR_CUSTOMER_SESSION_CONTEXT, ctx));
                        break;
                    }
                }
            }
        }
        return true;
    }

    @Override
    public void afterHandshake(
            ServerHttpRequest request,
            ServerHttpResponse response,
            WebSocketHandler wsHandler,
            Exception exception
    ) {
        // No-op
    }
}

