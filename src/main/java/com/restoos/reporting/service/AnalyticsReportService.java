package com.restoos.reporting.service;

import com.restoos.restaurant.service.RestaurantProfileService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * PostgreSQL aggregate reporting service for Owner Dashboard (OWN-01) and Analytics (OWN-15..17, RPT-01..14).
 * Uses restaurant_profiles.timezone (default Asia/Kolkata) and excludes CANCELLED/REJECTED from sales.
 */
@Service
@Transactional(readOnly = true)
public class AnalyticsReportService {

    private final JdbcTemplate jdbcTemplate;
    private final RestaurantProfileService restaurantProfileService;

    public AnalyticsReportService(
            JdbcTemplate jdbcTemplate,
            RestaurantProfileService restaurantProfileService
    ) {
        this.jdbcTemplate = jdbcTemplate;
        this.restaurantProfileService = restaurantProfileService;
    }

    public AnalyticsSnapshot getReport(LocalDate fromDate, LocalDate toDate) {
        String timezone = resolveTimezone();
        ZoneId zoneId = ZoneId.of(timezone);
        LocalDate end = toDate != null ? toDate : LocalDate.now(zoneId);
        LocalDate start = fromDate != null ? fromDate : end.minusDays(29);
        Instant startInstant = start.atStartOfDay(zoneId).toInstant();
        Instant endExclusiveInstant = end.plusDays(1).atStartOfDay(zoneId).toInstant();
        Timestamp fromTs = Timestamp.from(startInstant);
        Timestamp toTs = Timestamp.from(endExclusiveInstant);

        // RPT-01: Gross Order Value (excludes CANCELLED, REJECTED)
        BigDecimal grossOrderValue = scale2(jdbcTemplate.queryForObject("""
                SELECT COALESCE(SUM(subtotal_amount), 0.00)
                FROM orders
                WHERE placed_at >= ? AND placed_at < ?
                  AND status NOT IN ('CANCELLED', 'REJECTED')
                """, BigDecimal.class, fromTs, toTs));

        // RPT-02: Net Sales (total_amount - tax_amount for non-zero, non-refunded bills)
        BigDecimal netSales = scale2(jdbcTemplate.queryForObject("""
                SELECT COALESCE(SUM(total_amount - tax_amount), 0.00)
                FROM bills
                WHERE created_at >= ? AND created_at < ?
                  AND status NOT IN ('SETTLED_ZERO', 'REFUNDED')
                """, BigDecimal.class, fromTs, toTs));

        // RPT-03: Verified Collected Payments (SUCCESSFUL)
        BigDecimal collectedPayments = scale2(jdbcTemplate.queryForObject("""
                SELECT COALESCE(SUM(amount), 0.00)
                FROM payment_attempts
                WHERE created_at >= ? AND created_at < ?
                  AND status = 'SUCCESSFUL'
                """, BigDecimal.class, fromTs, toTs));

        // RPT-04: Outstanding Balances (OPEN, PAYMENT_PENDING)
        BigDecimal outstandingBalances = scale2(jdbcTemplate.queryForObject("""
                SELECT COALESCE(SUM(total_amount), 0.00)
                FROM bills
                WHERE status IN ('OPEN', 'PAYMENT_PENDING')
                """, BigDecimal.class));

        // RPT-05: Total Processed Refunds
        BigDecimal totalRefunds = scale2(jdbcTemplate.queryForObject("""
                SELECT COALESCE(SUM(amount), 0.00)
                FROM refunds
                WHERE created_at >= ? AND created_at < ?
                  AND status = 'PROCESSED'
                """, BigDecimal.class, fromTs, toTs));

        // RPT-06: Order Counts by Status
        Map<String, Long> orderCountsByStatus = new LinkedHashMap<>();
        jdbcTemplate.query("""
                SELECT status, COUNT(*) AS cnt
                FROM orders
                WHERE placed_at >= ? AND placed_at < ?
                GROUP BY status
                ORDER BY status
                """, rs -> {
            orderCountsByStatus.put(rs.getString("status"), rs.getLong("cnt"));
        }, fromTs, toTs);

        long validOrderCount = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM orders
                WHERE placed_at >= ? AND placed_at < ?
                  AND status NOT IN ('CANCELLED', 'REJECTED')
                """, Long.class, fromTs, toTs);

        // RPT-07: Average Order Value (Net Sales / valid orders)
        BigDecimal averageOrderValue = validOrderCount > 0
                ? netSales.divide(BigDecimal.valueOf(validOrderCount), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        // RPT-08: Top & Least Popular Items
        List<ItemMetric> itemPerformance = jdbcTemplate.query("""
                SELECT oi.menu_item_id,
                       MAX(oi.item_name_snapshot) AS item_name,
                       SUM(oi.quantity) AS total_qty,
                       COALESCE(SUM(oi.line_total_snapshot), 0.00) AS total_revenue
                FROM order_items oi
                JOIN orders o ON o.id = oi.order_id
                WHERE o.placed_at >= ? AND o.placed_at < ?
                  AND o.status NOT IN ('CANCELLED', 'REJECTED')
                  AND oi.item_status NOT IN ('CANCELLED', 'REJECTED')
                GROUP BY oi.menu_item_id
                ORDER BY total_qty DESC, total_revenue DESC
                """, (rs, rowNum) -> new ItemMetric(
                rs.getLong("menu_item_id"),
                rs.getString("item_name"),
                rs.getLong("total_qty"),
                scale2(rs.getBigDecimal("total_revenue"))
        ), fromTs, toTs);

        // RPT-09: Category Performance
        List<CategoryMetric> categoryPerformance = jdbcTemplate.query("""
                SELECT mc.id AS category_id,
                       mc.name AS category_name,
                       SUM(oi.quantity) AS total_qty,
                       COALESCE(SUM(oi.line_total_snapshot), 0.00) AS total_revenue
                FROM order_items oi
                JOIN orders o ON o.id = oi.order_id
                JOIN menu_items mi ON mi.id = oi.menu_item_id
                JOIN menu_categories mc ON mc.id = mi.category_id
                WHERE o.placed_at >= ? AND o.placed_at < ?
                  AND o.status NOT IN ('CANCELLED', 'REJECTED')
                  AND oi.item_status NOT IN ('CANCELLED', 'REJECTED')
                GROUP BY mc.id, mc.name
                ORDER BY total_revenue DESC
                """, (rs, rowNum) -> new CategoryMetric(
                rs.getLong("category_id"),
                rs.getString("category_name"),
                rs.getLong("total_qty"),
                scale2(rs.getBigDecimal("total_revenue"))
        ), fromTs, toTs);

        // RPT-10: Peak Ordering Hours (timezone-aware)
        List<HourlyMetric> peakHours = jdbcTemplate.query("""
                SELECT EXTRACT(HOUR FROM (placed_at AT TIME ZONE ?))::INT AS hour_of_day,
                       COUNT(*) AS order_count,
                       COALESCE(SUM(subtotal_amount), 0.00) AS gross_amount
                FROM orders
                WHERE placed_at >= ? AND placed_at < ?
                  AND status NOT IN ('CANCELLED', 'REJECTED')
                GROUP BY hour_of_day
                ORDER BY hour_of_day ASC
                """, (rs, rowNum) -> new HourlyMetric(
                rs.getInt("hour_of_day"),
                rs.getLong("order_count"),
                scale2(rs.getBigDecimal("gross_amount"))
        ), timezone, fromTs, toTs);

        // RPT-11: Average Prep & Service Times (minutes)
        Double avgPrepMinutes = jdbcTemplate.queryForObject("""
                SELECT COALESCE(AVG(EXTRACT(EPOCH FROM (r.occurred_at - a.occurred_at)) / 60.0), 0.0)
                FROM order_status_events a
                JOIN order_status_events r ON r.order_id = a.order_id
                WHERE a.to_status = 'ACCEPTED' AND r.to_status = 'READY'
                  AND r.occurred_at >= ? AND r.occurred_at < ?
                  AND r.occurred_at >= a.occurred_at
                """, Double.class, fromTs, toTs);

        Double avgServiceMinutes = jdbcTemplate.queryForObject("""
                SELECT COALESCE(AVG(EXTRACT(EPOCH FROM (s.occurred_at - r.occurred_at)) / 60.0), 0.0)
                FROM order_status_events r
                JOIN order_status_events s ON s.order_id = r.order_id
                WHERE r.to_status = 'READY' AND s.to_status = 'SERVED'
                  AND s.occurred_at >= ? AND s.occurred_at < ?
                  AND s.occurred_at >= r.occurred_at
                """, Double.class, fromTs, toTs);

        // RPT-12: Waiter Call Response Time (minutes)
        Double avgWaiterCallMinutes = jdbcTemplate.queryForObject("""
                SELECT COALESCE(AVG(EXTRACT(EPOCH FROM (resolved_at - created_at)) / 60.0), 0.0)
                FROM service_requests
                WHERE status = 'RESOLVED'
                  AND resolved_at IS NOT NULL
                  AND created_at >= ? AND created_at < ?
                """, Double.class, fromTs, toTs);

        // RPT-13: Payment Method Breakdown (SUCCESSFUL only)
        List<PaymentMethodMetric> paymentMethods = jdbcTemplate.query("""
                SELECT method,
                       COUNT(*) AS attempt_count,
                       COALESCE(SUM(amount), 0.00) AS total_amount
                FROM payment_attempts
                WHERE created_at >= ? AND created_at < ?
                  AND status = 'SUCCESSFUL'
                GROUP BY method
                ORDER BY total_amount DESC
                """, (rs, rowNum) -> new PaymentMethodMetric(
                rs.getString("method"),
                rs.getLong("attempt_count"),
                scale2(rs.getBigDecimal("total_amount"))
        ), fromTs, toTs);

        // RPT-14: Rejection / Cancellation Reasons
        List<ReasonMetric> cancellationReasons = jdbcTemplate.query("""
                SELECT COALESCE(NULLIF(TRIM(cancel_reason), ''), 'Unspecified') AS reason,
                       status,
                       COUNT(*) AS occurrence_count
                FROM orders
                WHERE placed_at >= ? AND placed_at < ?
                  AND status IN ('CANCELLED', 'REJECTED')
                GROUP BY reason, status
                ORDER BY occurrence_count DESC
                """, (rs, rowNum) -> new ReasonMetric(
                rs.getString("reason"),
                rs.getString("status"),
                rs.getLong("occurrence_count")
        ), fromTs, toTs);

        return new AnalyticsSnapshot(
                start,
                end,
                timezone,
                grossOrderValue,
                netSales,
                collectedPayments,
                outstandingBalances,
                totalRefunds,
                validOrderCount,
                orderCountsByStatus,
                averageOrderValue,
                itemPerformance,
                categoryPerformance,
                peakHours,
                round1(avgPrepMinutes),
                round1(avgServiceMinutes),
                round1(avgWaiterCallMinutes),
                paymentMethods,
                cancellationReasons
        );
    }

    private String resolveTimezone() {
        try {
            List<String> rows = jdbcTemplate.queryForList(
                    "SELECT timezone FROM restaurant_profiles WHERE singleton_key = 1", String.class);
            if (!rows.isEmpty() && rows.getFirst() != null && !rows.getFirst().isBlank()) {
                return rows.getFirst();
            }
        } catch (Exception ignored) {
        }
        return "Asia/Kolkata";
    }

    private static BigDecimal scale2(BigDecimal value) {
        return (value != null ? value : BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
    }

    private static double round1(Double value) {
        if (value == null || value.isNaN()) {
            return 0.0;
        }
        return BigDecimal.valueOf(value).setScale(1, RoundingMode.HALF_UP).doubleValue();
    }

    public record ItemMetric(Long menuItemId, String itemName, long quantitySold, BigDecimal revenue) {
    }

    public record CategoryMetric(Long categoryId, String categoryName, long quantitySold, BigDecimal revenue) {
    }

    public record HourlyMetric(int hourOfDay, long orderCount, BigDecimal grossAmount) {
    }

    public record PaymentMethodMetric(String method, long count, BigDecimal totalAmount) {
    }

    public record ReasonMetric(String reason, String status, long count) {
    }

    public record AnalyticsSnapshot(
            LocalDate fromDate,
            LocalDate toDate,
            String timezone,
            BigDecimal grossOrderValue,
            BigDecimal netSales,
            BigDecimal collectedPayments,
            BigDecimal outstandingBalances,
            BigDecimal totalRefunds,
            long validOrderCount,
            Map<String, Long> orderCountsByStatus,
            BigDecimal averageOrderValue,
            List<ItemMetric> itemPerformance,
            List<CategoryMetric> categoryPerformance,
            List<HourlyMetric> peakHours,
            double avgPrepMinutes,
            double avgServiceMinutes,
            double avgWaiterCallMinutes,
            List<PaymentMethodMetric> paymentMethods,
            List<ReasonMetric> cancellationReasons
    ) {
    }
}

