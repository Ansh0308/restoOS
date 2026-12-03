package com.restoos.restaurant.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.restoos.audit.ActorType;
import com.restoos.audit.AuditService;
import com.restoos.restaurant.domain.RestaurantProfile;
import com.restoos.restaurant.repository.RestaurantProfileRepository;
import com.restoos.shared.domain.DomainException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.ZoneId;
import java.util.Set;

/**
 * Service managing the single-restaurant configuration & regional/tax/rounding policies (FR-001, FR-031).
 */
@Service
public class RestaurantProfileService {

    private static final short SINGLETON_KEY = 1;
    private static final Set<String> ALLOWED_ROUNDING_MODES = Set.of("HALF_UP", "HALF_EVEN", "UP", "DOWN");

    private final RestaurantProfileRepository repository;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    public RestaurantProfileService(
            RestaurantProfileRepository repository,
            AuditService auditService,
            ObjectMapper objectMapper
    ) {
        this.repository = repository;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public RestaurantProfile getOrCreateProfile() {
        return repository.findBySingletonKey(SINGLETON_KEY)
                .orElseGet(() -> repository.save(new RestaurantProfile(
                        "The Urban Fork",
                        "Modern Indian & Continental Kitchen"
                )));
    }

    @Transactional
    public RestaurantProfile updateProfile(UpdateRestaurantSettingsCommand command, Long actorStaffId) {
        validateCommand(command);
        RestaurantProfile profile = getOrCreateProfile();

        String beforeSummary = "{\"currency\":\"" + profile.getCurrency()
                + "\",\"timezone\":\"" + profile.getTimezone()
                + "\",\"taxInclusive\":" + profile.isTaxInclusive()
                + ",\"serviceChargeRate\":" + profile.getServiceChargeRate() + "}";

        profile.updateSettings(
                command.name(),
                command.tagline(),
                command.address(),
                command.phone(),
                command.gstNumber(),
                command.currency(),
                command.timezone(),
                command.taxInclusive(),
                command.taxConfigJson(),
                command.serviceChargeRate(),
                command.roundingMode()
        );
        RestaurantProfile saved = repository.save(profile);

        String afterSummary = "{\"currency\":\"" + saved.getCurrency()
                + "\",\"timezone\":\"" + saved.getTimezone()
                + "\",\"taxInclusive\":" + saved.isTaxInclusive()
                + ",\"serviceChargeRate\":" + saved.getServiceChargeRate() + "}";

        auditService.record(
                ActorType.STAFF,
                actorStaffId,
                "RESTAURANT_PROFILE_UPDATED",
                "RestaurantProfile",
                String.valueOf(saved.getId()),
                beforeSummary,
                afterSummary,
                "Owner updated restaurant settings"
        );
        return saved;
    }

    private void validateCommand(UpdateRestaurantSettingsCommand command) {
        if (command.serviceChargeRate() == null || command.serviceChargeRate().compareTo(BigDecimal.ZERO) < 0) {
            throw DomainException.badRequest("INVALID_SERVICE_CHARGE",
                    "Service charge rate must be zero or positive.");
        }
        if (!ALLOWED_ROUNDING_MODES.contains(command.roundingMode())) {
            throw DomainException.badRequest("INVALID_ROUNDING_MODE",
                    "Rounding mode must be one of HALF_UP, HALF_EVEN, UP, DOWN.");
        }
        try {
            ZoneId.of(command.timezone().trim());
        } catch (Exception ex) {
            throw DomainException.badRequest("INVALID_TIMEZONE",
                    "Invalid IANA timezone: " + command.timezone());
        }
        try {
            objectMapper.readTree(command.taxConfigJson());
        } catch (JsonProcessingException ex) {
            throw DomainException.badRequest("INVALID_TAX_CONFIG",
                    "taxConfigJson must be valid JSON.");
        }
    }

    public record UpdateRestaurantSettingsCommand(
            String name,
            String tagline,
            String address,
            String phone,
            String gstNumber,
            String currency,
            String timezone,
            boolean taxInclusive,
            String taxConfigJson,
            BigDecimal serviceChargeRate,
            String roundingMode
    ) {
    }
}
