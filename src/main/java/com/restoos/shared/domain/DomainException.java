package com.restoos.shared.domain;

import org.springframework.http.HttpStatus;

import java.util.Objects;

/**
 * Base business exception carrying a machine-readable errorCode and HTTP status.
 */
public class DomainException extends RuntimeException {

    private final String errorCode;
    private final HttpStatus status;

    public DomainException(String errorCode, HttpStatus status, String message) {
        super(message);
        this.errorCode = Objects.requireNonNull(errorCode, "errorCode must not be null");
        this.status = Objects.requireNonNull(status, "status must not be null");
    }

    public static DomainException badRequest(String errorCode, String message) {
        return new DomainException(errorCode, HttpStatus.BAD_REQUEST, message);
    }

    public static DomainException unauthorized(String errorCode, String message) {
        return new DomainException(errorCode, HttpStatus.UNAUTHORIZED, message);
    }

    public static DomainException forbidden(String errorCode, String message) {
        return new DomainException(errorCode, HttpStatus.FORBIDDEN, message);
    }

    public static DomainException notFound(String errorCode, String message) {
        return new DomainException(errorCode, HttpStatus.NOT_FOUND, message);
    }

    public static DomainException conflict(String errorCode, String message) {
        return new DomainException(errorCode, HttpStatus.CONFLICT, message);
    }

    public String getErrorCode() {
        return errorCode;
    }

    public HttpStatus getStatus() {
        return status;
    }
}

