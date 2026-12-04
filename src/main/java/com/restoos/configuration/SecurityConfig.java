package com.restoos.configuration;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;

/**
 * RestoOS Spring Security 6 RBAC configuration (FR-024, 17-SECURITY-ARCHITECTURE-AND-THREAT-MODEL.md).
 * Enforces staff role-based access control, CSRF on browser routes, and 401/403 on protected APIs.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        // Static assets, health, login, and customer QR/session routes
                        .requestMatchers(
                                "/css/**", "/js/**", "/icons/**", "/images/**", "/webjars/**",
                                "/actuator/health/**", "/login", "/error",
                                "/t/**", "/customer/**", "/api/customer/**", "/api/webhooks/razorpay/**", "/ws/**"
                        ).permitAll()
                        // Owner-only restaurant configuration & accounting CSV exports (OWN-19, FR-039)
                        .requestMatchers("/admin/settings/**", "/api/admin/settings/**",
                                "/admin/erp/finance/exports/**", "/api/erp/exports/**")
                        .hasRole("OWNER")
                        // Billing & printable receipts (OWN-12, OWN-13, OWN-20)
                        .requestMatchers("/admin/bills/**", "/admin/payments/**", "/staff/bills/**")
                        .hasAnyRole("CASHIER", "MANAGER", "OWNER")
                        // Owner & Manager admin portal + ERP APIs
                        .requestMatchers("/admin/**", "/api/admin/**", "/api/erp/**")
                        .hasAnyRole("OWNER", "MANAGER")
                        // Kitchen Display System (KDS)
                        .requestMatchers("/kds/**", "/api/kds/**")
                        .hasAnyRole("KITCHEN_STAFF", "MANAGER", "OWNER")
                        // Generalised Waiter, Cashier, and Staff operational endpoints
                        .requestMatchers("/waiter/**", "/api/staff/**")
                        .hasAnyRole("WAITER", "CASHIER", "MANAGER", "OWNER")
                        .anyRequest().authenticated()
                )
                .formLogin(form -> form
                        .loginPage("/login")
                        .defaultSuccessUrl("/post-login", true)
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?logout")
                        .permitAll()
                )
                .csrf(csrf -> csrf
                        // Exempt Razorpay webhook (verified via raw-body X-Razorpay-Signature HMAC)
                        .ignoringRequestMatchers("/api/webhooks/razorpay/**")
                )
                .headers(headers -> headers
                        .contentTypeOptions(Customizer.withDefaults())
                        .frameOptions(frame -> frame.sameOrigin())
                        .referrerPolicy(referrer -> referrer
                                .policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
                )
                .exceptionHandling(ex -> ex
                        // Return 401 Unauthorized on unauthenticated /api/** calls; redirect browser routes to /login
                        .defaultAuthenticationEntryPointFor(
                                (request, response, authException) ->
                                        response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Unauthorized"),
                                request -> request.getRequestURI().startsWith("/api/")
                        )
                        .defaultAuthenticationEntryPointFor(
                                new LoginUrlAuthenticationEntryPoint("/login"),
                                request -> !request.getRequestURI().startsWith("/api/")
                        )
                );

        return http.build();
    }
}
