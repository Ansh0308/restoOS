package com.restoos.shared.contract;

import java.math.BigDecimal;
import java.util.List;

/**
 * Cross-module contract exposing billable order lines for a TableSession.
 * Consumed by Trith's billing module; simulated by FakeBillingOrderReader in EXEC-03.
 */
public interface BillingOrderContract {

    List<BillableOrderLine> findBillableLinesForSession(Long tableSessionId);

    record BillableOrderLine(
            Long orderId,
            Long orderItemId,
            String itemNameSnapshot,
            int quantity,
            BigDecimal unitPriceSnapshot,
            BigDecimal lineTotalSnapshot
    ) {
    }
}

