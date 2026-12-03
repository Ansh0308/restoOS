package com.restoos.shared.web;

import java.time.Instant;
import java.util.Map;

/**
 * Standard JSON error payload returned by GlobalExceptionHandler.
 */
public record ApiErrorResponse(
        Instant timestamp,
        int status,
        String errorCode,
        String message,
        String path,
        Map<String, String> fieldErrors
) {
}

