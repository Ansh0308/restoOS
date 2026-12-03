package com.restoos.restaurant.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;

/**
 * Single-restaurant configuration & regional/tax/rounding policy (FR-001, FR-031, OWN-19).
 */
@Entity
@Table(name = "restaurant_profiles")
public class RestaurantProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "singleton_key", nullable = false, unique = true)
    private short singletonKey = 1;

    @Column(name = "name", nullable = false, length = 120)
    private String name;

    @Column(name = "tagline", length = 180)
    private String tagline;

    @Column(name = "address", length = 255)
    private String address;

    @Column(name = "phone", length = 32)
    private String phone;

    @Column(name = "gst_number", length = 32)
    private String gstNumber;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency = "INR";

    @Column(name = "timezone", nullable = false, length = 64)
    private String timezone = "Asia/Kolkata";

    @Column(name = "tax_inclusive", nullable = false)
    private boolean taxInclusive = false;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "tax_config_json", nullable = false, columnDefinition = "jsonb")
    private String taxConfigJson = "{\"cgstRate\": 2.50, \"sgstRate\": 2.50}";

    @Column(name = "service_charge_rate", nullable = false, precision = 5, scale = 2)
    private BigDecimal serviceChargeRate = new BigDecimal("0.00");

    @Column(name = "rounding_mode", nullable = false, length = 20)
    private String roundingMode = RoundingMode.HALF_UP.name();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected RestaurantProfile() {
    }

    public RestaurantProfile(String name, String tagline) {
        this.singletonKey = 1;
        this.name = name.trim();
        this.tagline = tagline != null ? tagline.trim() : null;
        this.currency = "INR";
        this.timezone = "Asia/Kolkata";
        this.taxInclusive = false;
        this.taxConfigJson = "{\"cgstRate\": 2.50, \"sgstRate\": 2.50}";
        this.serviceChargeRate = new BigDecimal("0.00");
        this.roundingMode = RoundingMode.HALF_UP.name();
    }

    @PrePersist
    @PreUpdate
    void touchTimestamp() {
        this.updatedAt = Instant.now();
    }

    public void updateSettings(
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
        this.name = name.trim();
        this.tagline = tagline != null ? tagline.trim() : null;
        this.address = address != null ? address.trim() : null;
        this.phone = phone != null ? phone.trim() : null;
        this.gstNumber = gstNumber != null ? gstNumber.trim() : null;
        this.currency = currency.trim().toUpperCase();
        this.timezone = timezone.trim();
        this.taxInclusive = taxInclusive;
        this.taxConfigJson = taxConfigJson;
        this.serviceChargeRate = serviceChargeRate.setScale(2, RoundingMode.HALF_UP);
        this.roundingMode = roundingMode;
    }

    public Long getId() {
        return id;
    }

    public short getSingletonKey() {
        return singletonKey;
    }

    public String getName() {
        return name;
    }

    public String getTagline() {
        return tagline;
    }

    public String getAddress() {
        return address;
    }

    public String getPhone() {
        return phone;
    }

    public String getGstNumber() {
        return gstNumber;
    }

    public String getCurrency() {
        return currency;
    }

    public String getTimezone() {
        return timezone;
    }

    public boolean isTaxInclusive() {
        return taxInclusive;
    }

    public String getTaxConfigJson() {
        return taxConfigJson;
    }

    public BigDecimal getServiceChargeRate() {
        return serviceChargeRate;
    }

    public String getRoundingMode() {
        return roundingMode;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}

