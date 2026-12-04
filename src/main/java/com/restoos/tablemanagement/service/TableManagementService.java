package com.restoos.tablemanagement.service;

import com.restoos.audit.ActorType;
import com.restoos.audit.AuditService;
import com.restoos.dining.service.TableQrLookupContract;
import com.restoos.shared.domain.DomainException;
import com.restoos.tablemanagement.domain.DiningArea;
import com.restoos.tablemanagement.domain.DiningTable;
import com.restoos.tablemanagement.domain.TableQrIdentity;
import com.restoos.tablemanagement.repository.DiningAreaRepository;
import com.restoos.tablemanagement.repository.DiningTableRepository;
import com.restoos.tablemanagement.repository.TableQrIdentityRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Manages dining areas, physical tables, and revocable ZXing QR identities (FR-002, OWN-07, OWN-08).
 * Implements TableQrLookupContract so customer QR entry resolves directly against PostgreSQL.
 */
@Service
public class TableManagementService implements TableQrLookupContract {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final DiningAreaRepository areaRepository;
    private final DiningTableRepository tableRepository;
    private final TableQrIdentityRepository qrIdentityRepository;
    private final QrCodeGenerator qrCodeGenerator;
    private final AuditService auditService;
    private final String publicBaseUrl;

    public TableManagementService(
            DiningAreaRepository areaRepository,
            DiningTableRepository tableRepository,
            TableQrIdentityRepository qrIdentityRepository,
            QrCodeGenerator qrCodeGenerator,
            AuditService auditService,
            @Value("${restoos.public-base-url:http://localhost:8080}") String publicBaseUrl
    ) {
        this.areaRepository = areaRepository;
        this.tableRepository = tableRepository;
        this.qrIdentityRepository = qrIdentityRepository;
        this.qrCodeGenerator = qrCodeGenerator;
        this.auditService = auditService;
        this.publicBaseUrl = publicBaseUrl.endsWith("/")
                ? publicBaseUrl.substring(0, publicBaseUrl.length() - 1)
                : publicBaseUrl;
    }

    @Transactional(readOnly = true)
    public List<DiningArea> listAreas() {
        return areaRepository.findAllByOrderByDisplayOrderAscNameAsc();
    }

    @Transactional
    public DiningArea createArea(String name, int displayOrder, Long actorId) {
        if (name == null || name.isBlank()) {
            throw DomainException.badRequest("INVALID_AREA_NAME", "Area name is required");
        }
        String normalized = name.trim();
        if (areaRepository.existsByNameIgnoreCase(normalized)) {
            throw DomainException.conflict("DUPLICATE_AREA", "Dining area already exists: " + normalized);
        }
        DiningArea saved = areaRepository.save(new DiningArea(normalized, displayOrder));
        auditService.record(ActorType.STAFF, actorId, "DINING_AREA_CREATED", "DiningArea",
                saved.getId().toString(), null, "{\"name\":\"" + saved.getName() + "\"}", "Area added");
        return saved;
    }

    @Transactional(readOnly = true)
    public List<DiningTable> listTables() {
        return tableRepository.findAllWithAreaOrdered();
    }

    @Transactional(readOnly = true)
    public Map<Long, TableQrIdentity> mapActiveQrByTableId() {
        return qrIdentityRepository.findAllByActiveTrue().stream()
                .collect(Collectors.toMap(q -> q.getDiningTable().getId(), q -> q, (a, b) -> a));
    }

    @Transactional(readOnly = true)
    public DiningTable getTable(Long tableId) {
        return tableRepository.findWithAreaById(tableId)
                .orElseThrow(() -> DomainException.notFound("TABLE_NOT_FOUND", "Dining table not found: " + tableId));
    }

    @Transactional
    public DiningTable createTable(String tableCode, int capacity, Long areaId, Long actorId) {
        if (tableCode == null || tableCode.isBlank()) {
            throw DomainException.badRequest("INVALID_TABLE_CODE", "Table code is required");
        }
        String normalizedCode = tableCode.trim().toUpperCase();
        if (tableRepository.existsByTableCodeIgnoreCase(normalizedCode)) {
            throw DomainException.conflict("DUPLICATE_TABLE_CODE", "Table code already exists: " + normalizedCode);
        }
        DiningArea area = areaId != null
                ? areaRepository.findById(areaId)
                .orElseThrow(() -> DomainException.notFound("AREA_NOT_FOUND", "Dining area not found: " + areaId))
                : null;
        DiningTable saved = tableRepository.save(new DiningTable(normalizedCode, capacity, area));
        issueFreshQr(saved);
        auditService.record(ActorType.STAFF, actorId, "DINING_TABLE_CREATED", "DiningTable",
                saved.getId().toString(), null,
                "{\"tableCode\":\"" + saved.getTableCode() + "\",\"capacity\":" + saved.getCapacity() + "}",
                "Table created with active QR");
        return saved;
    }

    @Transactional
    public DiningTable updateTable(Long tableId, int capacity, Long areaId, boolean active, Long actorId) {
        DiningTable table = getTable(tableId);
        DiningArea area = areaId != null
                ? areaRepository.findById(areaId)
                .orElseThrow(() -> DomainException.notFound("AREA_NOT_FOUND", "Dining area not found: " + areaId))
                : null;
        table.update(capacity, area, active);
        DiningTable saved = tableRepository.save(table);
        auditService.record(ActorType.STAFF, actorId, "DINING_TABLE_UPDATED", "DiningTable",
                saved.getId().toString(), null,
                "{\"capacity\":" + saved.getCapacity() + ",\"active\":" + saved.isActive() + "}",
                "Table updated");
        return saved;
    }

    @Transactional(readOnly = true)
    public Optional<TableQrIdentity> findActiveQr(Long tableId) {
        return qrIdentityRepository.findByDiningTableIdAndActiveTrue(tableId);
    }

    @Transactional(readOnly = true)
    public List<TableQrIdentity> listQrHistory(Long tableId) {
        return qrIdentityRepository.findByDiningTableIdOrderByCreatedAtDesc(tableId);
    }

    @Transactional
    public TableQrIdentity getOrCreateActiveQr(Long tableId, Long actorId) {
        return qrIdentityRepository.findByDiningTableIdAndActiveTrue(tableId)
                .orElseGet(() -> {
                    DiningTable table = getTable(tableId);
                    TableQrIdentity created = issueFreshQr(table);
                    auditService.record(ActorType.STAFF, actorId, "TABLE_QR_CREATED", "TableQrIdentity",
                            created.getId().toString(), null,
                            "{\"diningTableId\":" + tableId + "}", "Initial QR created");
                    return created;
                });
    }

    @Transactional
    public TableQrIdentity rotateQr(Long tableId, Long actorId, String reason) {
        DiningTable table = getTable(tableId);
        Instant now = Instant.now();
        Optional<TableQrIdentity> existing = qrIdentityRepository.findByDiningTableIdAndActiveTrue(tableId);
        existing.ifPresent(activeQr -> {
            activeQr.revoke(actorId, now);
            qrIdentityRepository.saveAndFlush(activeQr);
        });
        TableQrIdentity replacement = issueFreshQr(table);
        auditService.record(ActorType.STAFF, actorId, "TABLE_QR_ROTATED", "TableQrIdentity",
                replacement.getId().toString(),
                existing.map(q -> "{\"revokedQrId\":" + q.getId() + "}").orElse(null),
                "{\"newQrId\":" + replacement.getId() + ",\"diningTableId\":" + tableId + "}",
                reason != null && !reason.isBlank() ? reason.trim() : "QR rotated by staff");
        return replacement;
    }

    @Transactional
    public void revokeQr(Long tableId, Long actorId, String reason) {
        TableQrIdentity activeQr = qrIdentityRepository.findByDiningTableIdAndActiveTrue(tableId)
                .orElseThrow(() -> DomainException.notFound("ACTIVE_QR_NOT_FOUND", "No active QR found for table: " + tableId));
        activeQr.revoke(actorId, Instant.now());
        qrIdentityRepository.saveAndFlush(activeQr);
        auditService.record(ActorType.STAFF, actorId, "TABLE_QR_REVOKED", "TableQrIdentity",
                activeQr.getId().toString(), "{\"active\":true}", "{\"active\":false}",
                reason != null && !reason.isBlank() ? reason.trim() : "QR revoked by staff");
    }

    @Transactional
    public byte[] generateActiveQrPng(Long tableId, Long actorId) {
        TableQrIdentity qr = getOrCreateActiveQr(tableId, actorId);
        return qrCodeGenerator.generatePng(buildTableEntryUrl(qr.getQrToken()), 320);
    }

    public String buildTableEntryUrl(String rawToken) {
        return publicBaseUrl + "/t/" + rawToken;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ResolvedTable> resolveByToken(String qrToken) {
        if (qrToken == null || qrToken.isBlank()) {
            return Optional.empty();
        }
        String hash = sha256Hex(qrToken.trim());
        return qrIdentityRepository.findActiveWithTableByTokenHash(hash)
                .map(TableQrIdentity::getDiningTable)
                .filter(DiningTable::isActive)
                .map(table -> new ResolvedTable(
                        table.getId(),
                        table.getTableCode(),
                        table.getDiningArea() != null ? table.getDiningArea().getName() : "Main Dining"
                ));
    }

    private TableQrIdentity issueFreshQr(DiningTable table) {
        String rawToken = generateRandomToken();
        String tokenHash = sha256Hex(rawToken);
        return qrIdentityRepository.saveAndFlush(new TableQrIdentity(table, tokenHash, rawToken));
    }

    private static String generateRandomToken() {
        byte[] bytes = new byte[24];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public static String sha256Hex(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashed);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }
}
