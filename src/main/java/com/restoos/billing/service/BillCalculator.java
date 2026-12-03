package com.restoos.billing.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.restoos.restaurant.domain.RestaurantProfile;
import com.restoos.shared.contract.BillingOrderContract.BillableOrderLine;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Iterator;
import java.util.List;

/**
 * Pure BigDecimal bill calculator following DEC-011 & RestaurantProfile tax/service/rounding policies.
 * Never hardcodes GST rates; reads configurable rates from RestaurantProfile.taxConfigJson.
 */
@Component
public class BillCalculator {

    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");

    private final ObjectMapper objectMapper;

    public BillCalculator(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public CalculationResult calculate(
            List<BillableOrderLine> lines,
            BigDecimal requestedDiscount,
            RestaurantProfile profile
    ) {
        RoundingMode roundingMode = RoundingMode.valueOf(profile.getRoundingMode());

        BigDecimal subtotal = lines.stream()
                .map(BillableOrderLine::lineTotalSnapshot)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal discount = requestedDiscount == null ? BigDecimal.ZERO : requestedDiscount.max(BigDecimal.ZERO);
        if (discount.compareTo(subtotal) > 0) {
            discount = subtotal;
        }
        discount = discount.setScale(2, RoundingMode.HALF_UP);

        BigDecimal netAfterDiscount = subtotal.subtract(discount);
        if (netAfterDiscount.compareTo(BigDecimal.ZERO) <= 0) {
            return new CalculationResult(
                    subtotal,
                    discount,
                    BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                    BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                    BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                    BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
            );
        }

        BigDecimal serviceRate = profile.getServiceChargeRate() == null
                ? BigDecimal.ZERO
                : profile.getServiceChargeRate();
        BigDecimal serviceCharge = netAfterDiscount
                .multiply(serviceRate)
                .divide(ONE_HUNDRED, 2, roundingMode);

        BigDecimal totalTaxRatePercent = extractTotalTaxRatePercent(profile.getTaxConfigJson());
        BigDecimal taxableBase = netAfterDiscount.add(serviceCharge);
        BigDecimal taxAmount;
        BigDecimal preRoundTotal;

        if (profile.isTaxInclusive()) {
            // Tax-inclusive extraction: tax = base - base / (1 + rate/100)
            BigDecimal divisor = BigDecimal.ONE.add(totalTaxRatePercent.divide(ONE_HUNDRED, 6, RoundingMode.HALF_UP));
            BigDecimal baseExclTax = taxableBase.divide(divisor, 2, roundingMode);
            taxAmount = taxableBase.subtract(baseExclTax).setScale(2, RoundingMode.HALF_UP);
            preRoundTotal = taxableBase;
        } else {
            taxAmount = taxableBase
                    .multiply(totalTaxRatePercent)
                    .divide(ONE_HUNDRED, 2, roundingMode);
            preRoundTotal = taxableBase.add(taxAmount);
        }

        BigDecimal roundedTotal = preRoundTotal.setScale(0, roundingMode).setScale(2, RoundingMode.HALF_UP);
        BigDecimal roundingAdjustment = roundedTotal.subtract(preRoundTotal).setScale(2, RoundingMode.HALF_UP);

        return new CalculationResult(
                subtotal,
                discount,
                serviceCharge,
                taxAmount,
                roundingAdjustment,
                roundedTotal
        );
    }

    private BigDecimal extractTotalTaxRatePercent(String taxConfigJson) {
        if (taxConfigJson == null || taxConfigJson.isBlank()) {
            return BigDecimal.ZERO;
        }
        try {
            JsonNode root = objectMapper.readTree(taxConfigJson);
            BigDecimal total = BigDecimal.ZERO;
            Iterator<JsonNode> elements = root.elements();
            while (elements.hasNext()) {
                JsonNode node = elements.next();
                if (node.isNumber()) {
                    total = total.add(node.decimalValue());
                }
            }
            return total.max(BigDecimal.ZERO);
        } catch (Exception ex) {
            return BigDecimal.ZERO;
        }
    }

    public record CalculationResult(
            BigDecimal subtotal,
            BigDecimal discountAmount,
            BigDecimal serviceCharge,
            BigDecimal taxAmount,
            BigDecimal roundingAdjustment,
            BigDecimal totalAmount
    ) {
    }
}

