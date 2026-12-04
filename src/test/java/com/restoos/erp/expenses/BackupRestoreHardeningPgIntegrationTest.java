package com.restoos.erp.expenses;

import com.restoos.erp.expenses.domain.ExpenseCategory;
import com.restoos.erp.expenses.domain.ExpensePaymentMethod;
import com.restoos.erp.expenses.service.CashDrawerService;
import com.restoos.erp.expenses.service.ExpenseService;
import com.restoos.erp.staffshifts.service.StaffShiftService;
import com.restoos.identity.domain.StaffRole;
import com.restoos.identity.domain.StaffUser;
import com.restoos.identity.service.StaffUserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.Container;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.MountableFile;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * IMP-3.4 PostgreSQL Backup & Restore Hardening Drill:
 * runs real pg_dump inside source PostgreSQL 16 (V1..V12), restores into a clean target PostgreSQL 16 container
 * using psql, and verifies Flyway history and ERP records are restored identically.
 */
@SpringBootTest
@Testcontainers
@ActiveProfiles("test")
class BackupRestoreHardeningPgIntegrationTest {

    @org.testcontainers.junit.jupiter.Container
    @ServiceConnection
    static PostgreSQLContainer<?> sourcePostgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @org.testcontainers.junit.jupiter.Container
    static PostgreSQLContainer<?> targetPostgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired private StaffUserService staffUserService;
    @Autowired private CashDrawerService cashDrawerService;
    @Autowired private ExpenseService expenseService;
    @Autowired private StaffShiftService staffShiftService;

    @Test
    void imp34BackupAndRestoreDrillPreservesV1ToV12SchemaAndErpData() throws Exception {
        String suffix = String.valueOf(System.nanoTime());
        StaffUser owner = staffUserService.createStaff(
                "dr_owner_" + suffix, "Backup Owner", "Owner@123", StaffRole.OWNER, null);
        var cash = cashDrawerService.openSession("DR_COUNTER", new BigDecimal("1500.00"), owner.getId());
        var expense = expenseService.recordExpense(
                LocalDate.now(), ExpenseCategory.MAINTENANCE, "POS printer servicing", "FixIt", "INV-DR-1",
                new BigDecimal("600.00"), BigDecimal.ZERO, ExpensePaymentMethod.CASH_DRAWER, cash.getId(), owner.getId());
        staffShiftService.clockInNow(owner.getId(), "GENERAL", cash.getId(), owner.getId());

        // Execute live pg_dump on source container
        Container.ExecResult dumpResult = sourcePostgres.execInContainer(
                "pg_dump",
                "-U", sourcePostgres.getUsername(),
                "-d", sourcePostgres.getDatabaseName(),
                "--clean", "--if-exists", "--no-owner", "--no-privileges"
        );
        assertThat(dumpResult.getExitCode())
                .withFailMessage("pg_dump failed: %s", dumpResult.getStderr())
                .isZero();
        String dumpSql = dumpResult.getStdout();
        assertThat(dumpSql).contains("cash_sessions").contains(expense.getExpenseNumber());

        // Transfer dump and execute psql restore into clean target PostgreSQL 16 container
        Path tempDump = Files.createTempFile("restoos-drill-", ".sql");
        try {
            Files.writeString(tempDump, dumpSql, StandardCharsets.UTF_8);
            targetPostgres.copyFileToContainer(
                    MountableFile.forHostPath(tempDump),
                    "/tmp/restoos-drill-backup.sql"
            );
        } finally {
            Files.deleteIfExists(tempDump);
        }
        Container.ExecResult restoreResult = targetPostgres.execInContainer(
                "psql", "-v", "ON_ERROR_STOP=1",
                "-U", targetPostgres.getUsername(),
                "-d", targetPostgres.getDatabaseName(),
                "-f", "/tmp/restoos-drill-backup.sql"
        );
        assertThat(restoreResult.getExitCode())
                .withFailMessage("psql restore failed: %s", restoreResult.getStderr())
                .isZero();

        // Verify restored Flyway V12 & ERP rows in target database via JDBC
        try (Connection conn = DriverManager.getConnection(
                targetPostgres.getJdbcUrl(), targetPostgres.getUsername(), targetPostgres.getPassword());
             Statement st = conn.createStatement()) {
            try (ResultSet rs = st.executeQuery(
                    "SELECT COUNT(*) FROM flyway_schema_history WHERE version = '12' AND success = TRUE")) {
                rs.next();
                assertThat(rs.getInt(1)).isEqualTo(1);
            }
            try (ResultSet rs = st.executeQuery(
                    "SELECT COUNT(*) FROM expenses WHERE expense_number = '" + expense.getExpenseNumber() + "'")) {
                rs.next();
                assertThat(rs.getInt(1)).isEqualTo(1);
            }
            try (ResultSet rs = st.executeQuery(
                    "SELECT COUNT(*) FROM staff_shifts WHERE cash_session_id = " + cash.getId())) {
                rs.next();
                assertThat(rs.getInt(1)).isEqualTo(1);
            }
        }
    }
}
