package com.restoos.dining.service;

import java.util.Optional;

/**
 * Lookup contract resolving a permanent table QR token to a dining table identity.
 */
public interface TableQrLookupContract {

    Optional<ResolvedTable> resolveByToken(String qrToken);

    record ResolvedTable(Long diningTableId, String tableCode, String areaName) {
    }
}

