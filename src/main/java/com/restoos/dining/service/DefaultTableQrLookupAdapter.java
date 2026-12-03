package com.restoos.dining.service;

import java.util.Map;
import java.util.Optional;

/**
 * Development/test fallback QR resolver active until Bhavin's tablemanagement module (T-02.2) is merged.
 */
public class DefaultTableQrLookupAdapter implements TableQrLookupContract {

    private static final Map<String, ResolvedTable> DEMO_TABLES = Map.of(
            "t-01", new ResolvedTable(1L, "T-01", "Main Hall"),
            "t-02", new ResolvedTable(2L, "T-02", "Main Hall"),
            "t-04", new ResolvedTable(4L, "T-04", "Courtyard")
    );

    @Override
    public Optional<ResolvedTable> resolveByToken(String qrToken) {
        if (qrToken == null || qrToken.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(DEMO_TABLES.get(qrToken.trim().toLowerCase()));
    }
}

