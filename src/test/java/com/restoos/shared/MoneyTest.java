package com.restoos.shared;

import com.restoos.shared.domain.DomainException;
import com.restoos.shared.domain.Money;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MoneyTest {

    @Test
    void enforcesScaleTwoHalfUpAndInrDefault() {
        Money price = Money.of(new BigDecimal("199.995"));

        assertThat(price.amount()).isEqualByComparingTo("200.00");
        assertThat(price.amount().scale()).isEqualTo(2);
        assertThat(price.currencyCode()).isEqualTo("INR");
    }

    @Test
    void supportsExactAdditionSubtractionAndMultiplication() {
        Money base = Money.of("149.50");
        Money tax = Money.of("7.48");

        Money total = base.add(tax);
        Money doubleBase = base.multiply(2);
        Money diff = total.subtract(tax);

        assertThat(total.amount()).isEqualByComparingTo("156.98");
        assertThat(doubleBase.amount()).isEqualByComparingTo("299.00");
        assertThat(diff.amount()).isEqualByComparingTo("149.50");
    }

    @Test
    void rejectsNegativeAmountsWhenRequiredNonNegative() {
        Money negative = Money.of("-10.00");

        assertThat(negative.isNegative()).isTrue();
        assertThatThrownBy(negative::requireNonNegative)
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("non-negative");
    }

    @Test
    void rejectsNullAmount() {
        assertThatThrownBy(() -> Money.of((BigDecimal) null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}

