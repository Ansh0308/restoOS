package com.restoos.menu;

import com.restoos.menu.service.LocalMediaStorageService;
import com.restoos.shared.domain.DomainException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.Resource;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LocalMediaStorageServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void storesValidPngAndRejectsSpoofedMimeOrTraversal() {
        LocalMediaStorageService storage = new LocalMediaStorageService(tempDir.toString());

        byte[] validPng = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x01};
        MockMultipartFile pngFile = new MockMultipartFile("imageFile", "../../evil.png", "image/png", validPng);

        String path = storage.storeMenuImage(pngFile);
        assertThat(path).startsWith("/images/menu/").endsWith(".png").doesNotContain("evil");

        String storedFilename = path.substring("/images/menu/".length());
        Resource loaded = storage.loadMenuImage(storedFilename);
        assertThat(loaded.exists()).isTrue();

        // Spoofed text claiming to be image/png must fail magic-byte check
        MockMultipartFile fakePng = new MockMultipartFile("imageFile", "fake.png", "image/png", "not-a-png".getBytes());
        assertThatThrownBy(() -> storage.storeMenuImage(fakePng))
                .isInstanceOf(DomainException.class)
                .extracting("errorCode")
                .isEqualTo("INVALID_MEDIA_SIGNATURE");

        // Path traversal must fail on load
        assertThatThrownBy(() -> storage.loadMenuImage("../secret.png"))
                .isInstanceOf(DomainException.class)
                .extracting("errorCode")
                .isEqualTo("INVALID_MEDIA_NAME");
    }
}
