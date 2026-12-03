package com.restoos.restaurant;

import com.restoos.restaurant.domain.RestaurantProfile;
import com.restoos.restaurant.service.RestaurantProfileService;
import com.restoos.shared.domain.DomainException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * TST-CFG-001: Verifies Flyway V2 migration, single-restaurant profile defaults (INR, Asia/Kolkata),
 * JSONB tax policy persistence, and validation invariants against PostgreSQL 16.
 */
@SpringBootTest
@Testcontainers
@ActiveProfiles("test")
class RestaurantProfileIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private RestaurantProfileService profileService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void defaultProfileUsesInrAndKolkataAndSupportsValidatedUpdates() {
        Integer v2Count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM flyway_schema_history WHERE version = '2' AND success = TRUE",
                Integer.class
        );
        assertThat(v2Count).isEqualTo(1);

        RestaurantProfile initial = profileService.getOrCreateProfile();
        assertThat(initial.getCurrency()).isEqualTo("INR");
        assertThat(initial.getTimezone()).isEqualTo("Asia/Kolkata");
        assertThat(initial.getServiceChargeRate()).isEqualByComparingTo("0.00");
        assertThat(initial.getRoundingMode()).isEqualTo("HALF_UP");

        RestaurantProfile updated = profileService.updateProfile(
                new RestaurantProfileService.UpdateRestaurantSettingsCommand(
                        "The Urban Fork",
                        "Modern Indian & Continental Kitchen",
                        "42 MG Road, Ahmedabad",
                        "+91-9876543210",
                        "24AABCU9603R1ZM",
                        "INR",
                        "Asia/Kolkata",
                        true,
                        "{\"cgstRate\": 2.50, \"sgstRate\": 2.50}",
                        new BigDecimal("5.00"),
                        "HALF_EVEN"
                ),
                1L
        );

        assertThat(updated.isTaxInclusive()).isTrue();
        assertThat(updated.getServiceChargeRate()).isEqualByComparingTo("5.00");
        assertThat(updated.getRoundingMode()).isEqualTo("HALF_EVEN");
        assertThat(updated.getGstNumber()).isEqualTo("24AABCU9603R1ZM");

        assertThatThrownBy(() -> profileService.updateProfile(
                new RestaurantProfileService.UpdateRestaurantSettingsCommand(
                        "The Urban Fork", null, null, null, null,
                        "INR", "Invalid/Zone", false, "{}", new BigDecimal("0.00"), "HALF_UP"
                ),
                1L
        )).isInstanceOf(DomainException.class)
                .hasMessageContaining("timezone");

        assertThatThrownBy(() -> profileService.updateProfile(
                new RestaurantProfileService.UpdateRestaurantSettingsCommand(
                        "The Urban Fork", null, null, null, null,
                        "INR", "Asia/Kolkata", false, "{}", new BigDecimal("-1.00"), "HALF_UP"
                ),
                1L
        )).isInstanceOf(DomainException.class)
                .hasMessageContaining("Service charge");
    }
}

