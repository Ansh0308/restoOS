package com.restoos.billing;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.restoos.billing.service.BillCalculator;
import com.restoos.restaurant.domain.RestaurantProfile;
import com.restoos.shared.contract.BillingOrderContract.BillableOrderLine;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * TST-BIL-001: Unit tests for BigDecimal combined bill calculation, configurable tax/service/rounding,
 * tax-inclusive extraction, and zero-value handling using simulated BillableOrderLine fixtures.
 */
class BillCalculatorTest {

    private final BillCalculator calculator = new BillCalculator(new ObjectMapper());

    @Test
    void calculatesTaxExclusiveWithDiscountServiceChargeAndRounding() {
        RestaurantProfile profile = new RestaurantProfile("The Urban Fork", "Kitchen");
        profile.updateSettings(
                "The Urban Fork", "Kitchen", null, null, null,
                "INR", "Asia/Kolkata", false,
                "{\"cgstRate\": 2.50, \"sgstRate\": 2.50}",
                new BigDecimal("5.00"), "HALF_UP"
        );

        List<BillableOrderLine> lines = List.of(
                new BillableOrderLine(1L, 10L, "Paneer Tikka Masala", 2, new BigDecimal("320.00"), new BigDecimal("640.00")),
                new BillableOrderLine(2L, 11L, "Butter Naan", 3, new BigDecimal("60.00"), new BigDecimal("180.00"))
        );

        // Subtotal = 820.00; Discount = 20.00 -> Net = 800.00
        // Service charge 5% of 800 = 40.00 -> Taxable = 840.00
        // Tax 5% of 840 = 42.00 -> Total = 882.00
        BillCalculator.CalculationResult result = calculator.calculate(lines, new BigDecimal("20.00"), profile);

        assertThat(result.subtotal()).isEqualByComparingTo("820.00");
        assertThat(result.discountAmount()).isEqualByComparingTo("20.00");
        assertThat(result.serviceCharge()).isEqualByComparingTo("40.00");
        assertThat(result.taxAmount()).isEqualByComparingTo("42.00");
        assertThat(result.roundingAdjustment()).isEqualByComparingTo("0.00");
        assertThat(result.totalAmount()).isEqualByComparingTo("882.00");
    }

    @Test
    void extractsTaxWhenTaxInclusiveEnabled() {
        RestaurantProfile profile = new RestaurantProfile("The Urban Fork", "Kitchen");
        profile.updateSettings(
                "The Urban Fork", "Kitchen", null, null, null,
                "INR", "Asia/Kolkata", true,
                "{\"cgstRate\": 2.50, \"sgstRate\": 2.50}",
                new BigDecimal("0.00"), "HALF_UP"
        );

        List<BillableOrderLine> lines = List.of(
                new BillableOrderLine(1L, 10L, "Masala Chai", 1, new BigDecimal("105.00"), new BigDecimal("105.00"))
        );

        // Inclusive 5% on 105.00 -> base = 100.00, tax = 5.00, total = 105.00
        BillCalculator.CalculationResult result = calculator.calculate(lines, BigDecimal.ZERO, profile);

        assertThat(result.subtotal()).isEqualByComparingTo("105.00");
        assertThat(result.taxAmount()).isEqualByComparingTo("5.00");
        assertThat(result.totalAmount()).isEqualByComparingTo("105.00");
    }

    @Test
    void handlesEmptyLinesAsZero() {
        RestaurantProfile profile = new RestaurantProfile("The Urban Fork", "Kitchen");
        BillCalculator.CalculationResult result = calculator.calculate(List.of(), BigDecimal.ZERO, profile);

        assertThat(result.subtotal()).isEqualByComparingTo("0.00");
        assertThat(result.totalAmount()).isEqualByComparingTo("0.00");
    }
}

