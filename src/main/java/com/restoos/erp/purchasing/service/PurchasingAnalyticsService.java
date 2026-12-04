package com.restoos.erp.purchasing.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

/**
 * Phase 3 Estimated Food Cost, Procurement & Wastage Reporting Service (FR-035, RPT-15, BR-REP-01).
 * Explicitly labels all cost metrics as ESTIMATED operational indicators (never audited accounting profit).
 */
@Service
@Transactional(readOnly = true)
public class PurchasingAnalyticsService {

    public static final String METHODOLOGY_LABEL =
            "ESTIMATED — Operational procurement & wastage indicator (not audited accounting profit)";

    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private final JdbcTemplate jdbcTemplate;

    public PurchasingAnalyticsService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public EstimatedFoodCostReport getEstimatedFoodCostReport(LocalDate fromDate, LocalDate toDate) {
        String timezone = resolveTimezone();
        ZoneId zoneId = ZoneId.of(timezone);
        LocalDate end = toDate != null ? toDate : LocalDate.now(zoneId);
        LocalDate start = fromDate != null ? fromDate : end.minusDays(29);
        Instant startInstant = start.atStartOfDay(zoneId).toInstant();
        Instant endExclusiveInstant = end.plusDays(1).atStartOfDay(zoneId).toInstant();
        Timestamp fromTs = Timestamp.from(startInstant);
        Timestamp toTs = Timestamp.from(endExclusiveInstant);

        BigDecimal totalPurchasesCost = scale2(jdbcTemplate.queryForObject("""
                SELECT COALESCE(SUM(total_received_cost), 0.00)
                FROM goods_receipts
                WHERE received_at >= ? AND received_at < ?
                """, BigDecimal.class, fromTs, toTs));

        BigDecimal estimatedWastageLoss = scale2(jdbcTemplate.queryForObject("""
                SELECT COALESCE(SUM(estimated_cost_loss), 0.00)
                FROM wastage_logs
                WHERE occurred_at >= ? AND occurred_at < ?
                """, BigDecimal.class, fromTs, toTs));

        BigDecimal estimatedShrinkageLoss = scale2(jdbcTemplate.queryForObject("""
                SELECT COALESCE(SUM(ABS(estimated_cost_impact)), 0.00)
                FROM stock_adjustments
                WHERE occurred_at >= ? AND occurred_at < ?
                  AND estimated_cost_impact < 0
                """, BigDecimal.class, fromTs, toTs));

        BigDecimal validFoodSalesRevenue = scale2(jdbcTemplate.queryForObject("""
                SELECT COALESCE(SUM(subtotal_amount), 0.00)
                FROM orders
                WHERE placed_at >= ? AND placed_at < ?
                  AND status NOT IN ('CANCELLED', 'REJECTED')
                """, BigDecimal.class, fromTs, toTs));

        BigDecimal estimatedTotalCost = totalPurchasesCost
                .add(estimatedWastageLoss)
                .add(estimatedShrinkageLoss)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal estimatedFoodCostPercent = validFoodSalesRevenue.compareTo(BigDecimal.ZERO) > 0
                ? estimatedTotalCost.multiply(HUNDRED).divide(validFoodSalesRevenue, 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        BigDecimal estimatedContributionMargin = validFoodSalesRevenue
                .subtract(estimatedTotalCost)
                .setScale(2, RoundingMode.HALF_UP);

        List<WastageReasonSummary> wastageByReason = jdbcTemplate.query("""
                SELECT reason_code,
                       COUNT(*) AS event_count,
                       COALESCE(SUM(quantity), 0.000) AS total_qty,
                       COALESCE(SUM(estimated_cost_loss), 0.00) AS estimated_loss
                FROM wastage_logs
                WHERE occurred_at >= ? AND occurred_at < ?
                GROUP BY reason_code
                ORDER BY estimated_loss DESC, reason_code ASC
                """,
                (rs, rowNum) -> new WastageReasonSummary(
                        rs.getString("reason_code"),
                        rs.getLong("event_count"),
                        rs.getBigDecimal("total_qty").setScale(3, RoundingMode.HALF_UP),
                        scale2(rs.getBigDecimal("estimated_loss"))
                ),
                fromTs, toTs
        );

        return new EstimatedFoodCostReport(
                true,
                METHODOLOGY_LABEL,
                start,
                end,
                timezone,
                totalPurchasesCost,
                estimatedWastageLoss,
                estimatedShrinkageLoss,
                estimatedTotalCost,
                validFoodSalesRevenue,
                estimatedFoodCostPercent,
                estimatedContributionMargin,
                wastageByReason
        );
    }

    private String resolveTimezone() {
        List<String> rows = jdbcTemplate.queryForList(
                "SELECT timezone FROM restaurant_profiles WHERE singleton_key = 1", String.class);
        if (!rows.isEmpty() && rows.getFirst() != null && !rows.getFirst().isBlank()) {
            return rows.getFirst();
        }
        return "Asia/Kolkata";
    }

    private static BigDecimal scale2(BigDecimal value) {
        return value != null
                ? value.setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }

    public record EstimatedFoodCostReport(
            boolean estimated,
            String methodologyLabel,
            LocalDate fromDate,
            LocalDate toDate,
            String timezone,
            BigDecimal totalPurchasesCost,
            BigDecimal estimatedWastageLoss,
            BigDecimal estimatedShrinkageLoss,
            BigDecimal estimatedTotalCost,
            BigDecimal validFoodSalesRevenue,
            BigDecimal estimatedFoodCostPercent,
            BigDecimal estimatedContributionMargin,
            List<WastageReasonSummary> wastageByReason
    ) {
    }

    public record WastageReasonSummary(
            String reasonCode,
            long eventCount,
            BigDecimal totalQuantity,
            BigDecimal estimatedCostLoss
    ) {
    }
}
