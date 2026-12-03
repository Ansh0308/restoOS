package com.restoos.billing.service;

import com.restoos.billing.domain.Bill;
import com.restoos.ordering.domain.Order;
import com.restoos.ordering.service.OrderPlacementService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Coordinates staff post-acceptance order cancellation with atomic combined Bill recalculation (FR-027, OWN-11).
 */
@Service
public class StaffCancellationService {

    private final OrderPlacementService orderPlacementService;
    private final BillService billService;

    public StaffCancellationService(OrderPlacementService orderPlacementService, BillService billService) {
        this.orderPlacementService = orderPlacementService;
        this.billService = billService;
    }

    @Transactional
    public CancellationResult cancelOrderAndRecalculateBill(Long orderId, Long staffId, String reason) {
        Order cancelledOrder = orderPlacementService.cancelByStaff(orderId, staffId, reason);
        Bill recalculatedBill = billService.recalculateForSession(cancelledOrder.getTableSessionId(), null, staffId);
        return new CancellationResult(cancelledOrder, recalculatedBill);
    }

    public record CancellationResult(Order cancelledOrder, Bill recalculatedBill) {
    }
}

