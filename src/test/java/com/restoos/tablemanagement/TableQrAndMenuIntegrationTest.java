package com.restoos.tablemanagement;

import com.restoos.dining.service.TableQrLookupContract;
import com.restoos.menu.domain.DietaryTag;
import com.restoos.menu.domain.MenuCategory;
import com.restoos.menu.domain.MenuItem;
import com.restoos.menu.domain.ModifierGroup;
import com.restoos.menu.domain.ModifierOption;
import com.restoos.menu.service.MenuManagementService;
import com.restoos.shared.contract.MenuReadContract;
import com.restoos.tablemanagement.domain.DiningArea;
import com.restoos.tablemanagement.domain.DiningTable;
import com.restoos.tablemanagement.domain.TableQrIdentity;
import com.restoos.tablemanagement.service.TableManagementService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * TST-QR-001 & TST-MNU-002: Verifies Flyway V3 migration, partial unique index uq_table_one_active_qr,
 * ZXing QR generation/rotation/revocation, MenuReadContract, BigDecimal prices, and modifiers against PG 16.
 */
@SpringBootTest
@Testcontainers
@ActiveProfiles("test")
class TableQrAndMenuIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private TableManagementService tableService;

    @Autowired
    private TableQrLookupContract qrLookupContract;

    @Autowired
    private MenuManagementService menuService;

    @Autowired
    private MenuReadContract menuReadContract;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void tstQr001TableQrGenerationRotationRevocationAndPartialUniqueIndex() {
        Integer v3Count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM flyway_schema_history WHERE version = '3' AND success = TRUE",
                Integer.class
        );
        assertThat(v3Count).isEqualTo(1);

        DiningArea area = tableService.createArea("Patio", 1, 1L);
        DiningTable table = tableService.createTable("P-01", 4, area.getId(), 1L);

        TableQrIdentity initialQr = tableService.findActiveQr(table.getId()).orElseThrow();
        String initialRawToken = initialQr.getQrToken();
        assertThat(initialRawToken).isNotBlank();

        Optional<TableQrLookupContract.ResolvedTable> resolved = qrLookupContract.resolveByToken(initialRawToken);
        assertThat(resolved).isPresent();
        assertThat(resolved.get().tableCode()).isEqualTo("P-01");
        assertThat(resolved.get().areaName()).isEqualTo("Patio");

        byte[] png = tableService.generateActiveQrPng(table.getId(), 1L);
        assertThat(png[0] & 0xFF).isEqualTo(0x89);

        // Enforce PostgreSQL partial unique index uq_table_one_active_qr directly
        assertThatThrownBy(() -> jdbcTemplate.update(
                "INSERT INTO table_qr_identities (dining_table_id, token_hash, qr_token, is_active) VALUES (?, ?, ?, TRUE)",
                table.getId(), "b".repeat(64), "duplicate-active-token"
        )).isInstanceOf(DataIntegrityViolationException.class);

        // Rotate revokes previous QR immediately and issues replacement
        TableQrIdentity rotated = tableService.rotateQr(table.getId(), 1L, "Sticker replaced");
        assertThat(qrLookupContract.resolveByToken(initialRawToken)).isEmpty();
        assertThat(qrLookupContract.resolveByToken(rotated.getQrToken())).isPresent();

        tableService.revokeQr(table.getId(), 1L, "Out of service");
        assertThat(qrLookupContract.resolveByToken(rotated.getQrToken())).isEmpty();
    }

    @Test
    void tstMnu002MenuCrudModifiersAndMenuReadContract() {
        MenuCategory category = menuService.createCategory("Main Course", 2, 1L);
        assertThat(menuReadContract.isCategoryActive(category.getId())).isTrue();

        MenuItem item = menuService.createItem(
                new MenuManagementService.SaveMenuItemCommand(
                        category.getId(),
                        "Dal Makhani",
                        "Slow cooked black lentils",
                        new BigDecimal("360.50"),
                        DietaryTag.VEG,
                        "Dairy",
                        true
                ),
                null,
                1L
        );

        ModifierGroup group = menuService.addModifierGroup(item.getId(), "Butter Level", true, 1, 1L);
        ModifierOption option = menuService.addModifierOption(group.getId(), "Extra Makhan", new BigDecimal("45.00"), 1L);
        assertThat(option.getPriceDelta()).isEqualByComparingTo("45.00");

        Optional<MenuReadContract.MenuItemView> found = menuReadContract.findActiveItem(item.getId());
        assertThat(found).isPresent();
        assertThat(found.get().unitPrice()).isEqualByComparingTo("360.50");
        assertThat(found.get().vegetarian()).isTrue();

        // Toggling availability hides item from sellable list
        menuService.toggleAvailability(item.getId(), false, 1L);
        assertThat(menuReadContract.findActiveItemsByIds(List.of(item.getId()))).isEmpty();

        menuService.archiveItem(item.getId(), 1L);
        assertThat(menuReadContract.findActiveItem(item.getId())).isEmpty();
    }
}
