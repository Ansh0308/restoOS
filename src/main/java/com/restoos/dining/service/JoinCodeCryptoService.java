package com.restoos.dining.service;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.UUID;

/**
 * Server-keyed HMAC-SHA256 join code generator/verifier and 256-bit customer token hasher.
 */
@Service
@EnableConfigurationProperties(DiningProperties.class)
public class JoinCodeCryptoService {

    private static final char[] CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".toCharArray();
    private static final int JOIN_CODE_LENGTH = 6;
    private static final int TOKEN_BYTE_LENGTH = 32;
    private static final HexFormat HEX = HexFormat.of();

    private final SecureRandom secureRandom = new SecureRandom();
    private final DiningProperties properties;

    public JoinCodeCryptoService(DiningProperties properties) {
        this.properties = properties;
    }

    public String generateJoinCode() {
        StringBuilder sb = new StringBuilder(JOIN_CODE_LENGTH);
        for (int i = 0; i < JOIN_CODE_LENGTH; i++) {
            sb.append(CODE_ALPHABET[secureRandom.nextInt(CODE_ALPHABET.length)]);
        }
        return sb.toString();
    }

    public String hashJoinCode(UUID tableSessionPublicId, String rawCode) {
        if (tableSessionPublicId == null || rawCode == null || rawCode.isBlank()) {
            throw new IllegalArgumentException("tableSessionPublicId and rawCode are required");
        }
        String normalized = rawCode.trim().toUpperCase(Locale.ROOT);
        String payload = tableSessionPublicId + ":" + normalized;
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            SecretKeySpec keySpec = new SecretKeySpec(
                    properties.getJoinCodePepper().getBytes(StandardCharsets.UTF_8),
                    "HmacSHA256"
            );
            mac.init(keySpec);
            return HEX.formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Unable to compute HMAC-SHA256 join code digest", ex);
        }
    }

    public boolean matchesJoinCode(UUID tableSessionPublicId, String rawCode, String expectedHash) {
        if (expectedHash == null || rawCode == null || rawCode.isBlank()) {
            return false;
        }
        String candidateHash = hashJoinCode(tableSessionPublicId, rawCode);
        return MessageDigest.isEqual(
                candidateHash.getBytes(StandardCharsets.UTF_8),
                expectedHash.getBytes(StandardCharsets.UTF_8)
        );
    }

    public String generateCustomerToken() {
        byte[] bytes = new byte[TOKEN_BYTE_LENGTH];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public String hashCustomerToken(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new IllegalArgumentException("Customer token must not be blank");
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HEX.formatHex(digest.digest(rawToken.trim().getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 algorithm unavailable", ex);
        }
    }
}

