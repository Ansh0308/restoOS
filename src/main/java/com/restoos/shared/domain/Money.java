package com.restoos.shared.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Immutable monetary value object enforcing BigDecimal scale=2 (HALF_UP) and INR default.
 */
public record Money(BigDecimal amount, String currencyCode) {

    public static final String DEFAULT_CURRENCY = "INR";
    public static final int SCALE = 2;
    public static final RoundingMode ROUNDING_MODE = RoundingMode.HALF_UP;

    public Money {
        if (amount == null) {
            throw new IllegalArgumentException("Monetary amount must not be null");
        }
        if (currencyCode == null || currencyCode.isBlank()) {
            throw new IllegalArgumentException("Currency code must not be blank");
        }
        amount = amount.setScale(SCALE, ROUNDING_MODE);
        currencyCode = currencyCode.trim().toUpperCase();
    }

    public static Money of(BigDecimal amount) {
        return new Money(amount, DEFAULT_CURRENCY);
    }

    public static Money of(String amount) {
        if (amount == null || amount.isBlank()) {
            throw new IllegalArgumentException("Monetary amount string must not be blank");
        }
        return new Money(new BigDecimal(amount.trim()), DEFAULT_CURRENCY);
    }

    public static Money zero() {
        return new Money(BigDecimal.ZERO, DEFAULT_CURRENCY);
    }

    public Money add(Money other) {
        requireSameCurrency(other);
        return new Money(this.amount.add(other.amount), this.currencyCode);
    }

    public Money subtract(Money other) {
        requireSameCurrency(other);
        return new Money(this.amount.subtract(other.amount), this.currencyCode);
    }

    public Money multiply(int quantity) {
        return new Money(this.amount.multiply(BigDecimal.valueOf(quantity)), this.currencyCode);
    }

    public Money multiply(BigDecimal factor) {
        if (factor == null) {
            throw new IllegalArgumentException("Factor must not be null");
        }
        return new Money(this.amount.multiply(factor), this.currencyCode);
    }

    public boolean isNegative() {
        return this.amount.compareTo(BigDecimal.ZERO) < 0;
    }

    public boolean isPositive() {
        return this.amount.compareTo(BigDecimal.ZERO) > 0;
    }

    public Money requireNonNegative() {
        if (isNegative()) {
            throw DomainException.badRequest("NEGATIVE_AMOUNT", "Monetary amount must be non-negative: " + amount);
        }
        return this;
    }

    private void requireSameCurrency(Money other) {
        Objects.requireNonNull(other, "Other Money must not be null");
        if (!this.currencyCode.equals(other.currencyCode)) {
            throw new IllegalArgumentException(
                    "Currency mismatch: " + this.currencyCode + " vs " + other.currencyCode);
        }
    }
}

