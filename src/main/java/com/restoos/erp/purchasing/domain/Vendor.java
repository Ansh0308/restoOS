package com.restoos.erp.purchasing.domain;

import com.restoos.shared.domain.BaseEntity;
import com.restoos.shared.domain.DomainException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.util.UUID;

/**
 * Ingredient supplier directory entry (FR-034).
 */
@Entity
@Table(name = "vendors")
public class Vendor extends BaseEntity {

    @Column(name = "public_id", nullable = false, unique = true, updatable = false)
    private UUID publicId;

    @Column(name = "name", nullable = false, unique = true, length = 120)
    private String name;

    @Column(name = "contact_person", length = 120)
    private String contactPerson;

    @Column(name = "phone", length = 32)
    private String phone;

    @Column(name = "email", length = 120)
    private String email;

    @Column(name = "gst_number", length = 32)
    private String gstNumber;

    @Column(name = "address", length = 255)
    private String address;

    @Column(name = "payment_terms", length = 120)
    private String paymentTerms;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Version
    @Column(name = "version", nullable = false)
    private Long version = 0L;

    protected Vendor() {
    }

    public static Vendor create(
            String name,
            String contactPerson,
            String phone,
            String email,
            String gstNumber,
            String address,
            String paymentTerms
    ) {
        if (name == null || name.isBlank()) {
            throw DomainException.badRequest("VENDOR_NAME_REQUIRED", "Vendor name is required.");
        }
        Vendor v = new Vendor();
        v.publicId = UUID.randomUUID();
        v.name = name.trim();
        v.contactPerson = trimOrNull(contactPerson);
        v.phone = trimOrNull(phone);
        v.email = trimOrNull(email);
        v.gstNumber = trimOrNull(gstNumber);
        v.address = trimOrNull(address);
        v.paymentTerms = trimOrNull(paymentTerms);
        v.active = true;
        return v;
    }

    public void update(
            String name,
            String contactPerson,
            String phone,
            String email,
            String gstNumber,
            String address,
            String paymentTerms,
            boolean active
    ) {
        if (name == null || name.isBlank()) {
            throw DomainException.badRequest("VENDOR_NAME_REQUIRED", "Vendor name is required.");
        }
        this.name = name.trim();
        this.contactPerson = trimOrNull(contactPerson);
        this.phone = trimOrNull(phone);
        this.email = trimOrNull(email);
        this.gstNumber = trimOrNull(gstNumber);
        this.address = trimOrNull(address);
        this.paymentTerms = trimOrNull(paymentTerms);
        this.active = active;
    }

    public void deactivate() {
        this.active = false;
    }

    private static String trimOrNull(String value) {
        return value != null && !value.isBlank() ? value.trim() : null;
    }

    public UUID getPublicId() {
        return publicId;
    }

    public String getName() {
        return name;
    }

    public String getContactPerson() {
        return contactPerson;
    }

    public String getPhone() {
        return phone;
    }

    public String getEmail() {
        return email;
    }

    public String getGstNumber() {
        return gstNumber;
    }

    public String getAddress() {
        return address;
    }

    public String getPaymentTerms() {
        return paymentTerms;
    }

    public boolean isActive() {
        return active;
    }

    public Long getVersion() {
        return version;
    }
}
