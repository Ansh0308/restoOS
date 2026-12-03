package com.restoos.identity.service;

import com.restoos.audit.ActorType;
import com.restoos.audit.AuditService;
import com.restoos.identity.domain.StaffRole;
import com.restoos.identity.domain.StaffUser;
import com.restoos.identity.repository.StaffUserRepository;
import com.restoos.shared.domain.DomainException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Application service for individual staff account lifecycle management (OWN-09, FR-024).
 */
@Service
public class StaffUserService {

    private final StaffUserRepository staffUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    public StaffUserService(
            StaffUserRepository staffUserRepository,
            PasswordEncoder passwordEncoder,
            AuditService auditService
    ) {
        this.staffUserRepository = staffUserRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<StaffUser> listAll() {
        return staffUserRepository.findAllByOrderByIdAsc();
    }

    @Transactional(readOnly = true)
    public StaffUser getById(Long id) {
        return staffUserRepository.findById(id)
                .orElseThrow(() -> DomainException.notFound("STAFF_NOT_FOUND",
                        "Staff user not found: " + id));
    }

    @Transactional
    public StaffUser createStaff(
            String username,
            String fullName,
            String rawPassword,
            StaffRole role,
            StaffPrincipal actor
    ) {
        String normalizedUsername = username.trim().toLowerCase();
        if (staffUserRepository.existsByUsernameIgnoreCase(normalizedUsername)) {
            throw DomainException.conflict("USERNAME_EXISTS",
                    "Username already exists: " + normalizedUsername);
        }
        enforceOwnerEscalationRule(role, actor);

        String encoded = passwordEncoder.encode(rawPassword);
        StaffUser saved = staffUserRepository.save(new StaffUser(normalizedUsername, fullName, encoded, role));

        auditService.record(
                ActorType.STAFF,
                actor != null ? actor.getStaffId() : null,
                "STAFF_USER_CREATED",
                "StaffUser",
                String.valueOf(saved.getId()),
                null,
                "{\"username\":\"" + saved.getUsername() + "\",\"role\":\"" + saved.getRole().name() + "\"}",
                "Staff account created"
        );
        return saved;
    }

    @Transactional
    public StaffUser updateStaff(
            Long id,
            String fullName,
            StaffRole role,
            boolean active,
            String newRawPassword,
            StaffPrincipal actor
    ) {
        StaffUser existing = getById(id);
        enforceOwnerEscalationRule(existing.getRole(), actor);
        enforceOwnerEscalationRule(role, actor);

        String beforeJson = "{\"role\":\"" + existing.getRole().name() + "\",\"active\":" + existing.isActive() + "}";
        existing.updateProfile(fullName, role, active);
        if (newRawPassword != null && !newRawPassword.isBlank()) {
            existing.changePasswordHash(passwordEncoder.encode(newRawPassword));
        }
        StaffUser saved = staffUserRepository.save(existing);

        auditService.record(
                ActorType.STAFF,
                actor != null ? actor.getStaffId() : null,
                "STAFF_USER_UPDATED",
                "StaffUser",
                String.valueOf(saved.getId()),
                beforeJson,
                "{\"role\":\"" + saved.getRole().name() + "\",\"active\":" + saved.isActive() + "}",
                "Staff account updated"
        );
        return saved;
    }

    private void enforceOwnerEscalationRule(StaffRole targetRole, StaffPrincipal actor) {
        if (targetRole == StaffRole.OWNER && actor != null && actor.getRole() != StaffRole.OWNER) {
            throw DomainException.forbidden("OWNER_ROLE_RESTRICTED",
                    "Only an OWNER can create or modify an OWNER account.");
        }
    }
}
