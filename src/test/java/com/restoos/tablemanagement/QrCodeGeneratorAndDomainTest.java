package com.restoos.tablemanagement;

import com.restoos.shared.domain.DomainException;
import com.restoos.tablemanagement.domain.DiningArea;
import com.restoos.tablemanagement.domain.DiningTable;
import com.restoos.tablemanagement.service.QrCodeGenerator;
import com.restoos.tablemanagement.service.TableManagementService;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class QrCodeGeneratorAndDomainTest {

    @Test
    void generatesValidZxingPngBytes() {
        QrCodeGenerator generator = new QrCodeGenerator();
        byte[] png = generator.generatePng("http://localhost:8080/t/sample-token-123", 320);

        assertThat(png.length).isGreaterThan(100);
        // PNG magic bytes: 89 50 4E 47
        assertThat(png[0] & 0xFF).isEqualTo(0x89);
        assertThat(png[1]).isEqualTo((byte) 'P');
        assertThat(png[2]).isEqualTo((byte) 'N');
        assertThat(png[3]).isEqualTo((byte) 'G');
    }

    @Test
    void enforcesTableInvariantsAndDeterministicSha256() {
        DiningArea area = new DiningArea("Courtyard", 1);
        DiningTable table = new DiningTable("t-05", 4, area);
        assertThat(table.getTableCode()).isEqualTo("T-05");
        assertThat(table.getPublicId()).isNotNull();

        assertThatThrownBy(() -> new DiningTable("T-06", 0, area))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("capacity");

        String h1 = TableManagementService.sha256Hex("secret-token");
        String h2 = TableManagementService.sha256Hex("secret-token");
        assertThat(h1).hasSize(64).isEqualTo(h2);
    }
}
