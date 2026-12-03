package com.restoos.billing.service;

import com.restoos.audit.ActorType;
import com.restoos.audit.AuditService;
import com.restoos.billing.domain.Bill;
import com.restoos.billing.domain.BillLine;
import com.restoos.billing.domain.BillStatus;
import com.restoos.billing.repository.BillRepository;
import com.restoos.restaurant.domain.RestaurantProfile;
import com.restoos.restaurant.service.RestaurantProfileService;
import com.restoos.shared.contract.BillingOrderContract;
import com.restoos.shared.contract.BillingOrderContract.BillableOrderLine;
import com.restoos.shared.domain.DomainException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * Combined session billing service (FR-017, DEC-011, ADR-009).
 */
@Service
public class BillService {

    private final BillRepository billRepository;
    private final BillingOrderContract billingOrderContract;
    private final RestaurantProfileService restaurantProfileService;
    private final BillCalculator billCalculator;
    private final AuditService auditService;

    public BillService(
            BillRepository billRepository,
            BillingOrderContract billingOrderContract,
            RestaurantProfileService restaurantProfileService,
            BillCalculator billCalculator,
            AuditService auditService
    ) {
        this.billRepository = billRepository;
        this.billingOrderContract = billingOrderContract;
        this.restaurantProfileService = restaurantProfileService;
        this.billCalculator = billCalculator;
        this.auditService = auditService;
    }

    @Transactional
    public Bill getOrCalculateForSession(Long tableSessionId) {
        Bill existing = billRepository.findByTableSessionId(tableSessionId).orElse(null);
        if (existing != null && (existing.getStatus() == BillStatus.PAID
                || existing.getStatus() == BillStatus.PARTIALLY_REFUNDED
                || existing.getStatus() == BillStatus.REFUNDED)) {
            return existing;
        }
        BigDecimal currentDiscount = existing != null ? existing.getDiscountAmount() : BigDecimal.ZERO;
        return recalculateInternal(tableSessionId, existing, currentDiscount, null);
    }

    @Transactional
    public Bill recalculateForSession(Long tableSessionId, BigDecimal discountAmount, Long actorStaffId) {
        Bill existing = billRepository.findByTableSessionId(tableSessionId).orElse(null);
        if (existing != null && existing.getStatus() == BillStatus.PAID) {
            throw DomainException.conflict("BILL_ALREADY_PAID",
                    "Cannot recalculate a bill that is already PAID.");
        }
        return recalculateInternal(tableSessionId, existing, discountAmount, actorStaffId);
    }

    @Transactional(readOnly = true)
    public List<Bill> listAllBills() {
        return billRepository.findAllByOrderByUpdatedAtDesc();
    }

    @Transactional(readOnly = true)
    public Bill getBillById(Long billId) {
        return billRepository.findWithLinesById(billId)
                .orElseThrow(() -> DomainException.notFound("BILL_NOT_FOUND", "Bill not found: " + billId));
    }

    private Bill recalculateInternal(
            Long tableSessionId,
            Bill existing,
            BigDecimal discountAmount,
            Long actorStaffId
    ) {
        List<BillableOrderLine> lines = billingOrderContract.findBillableLinesForSession(tableSessionId);
        RestaurantProfile profile = restaurantProfileService.getOrCreateProfile();
        BillCalculator.CalculationResult calc = billCalculator.calculate(lines, discountAmount, profile);

        Bill bill = existing != null ? existing : new Bill(tableSessionId);
        BillStatus nextStatus = (lines.isEmpty() && calc.totalAmount().compareTo(BigDecimal.ZERO) == 0)
                ? BillStatus.SETTLED_ZERO
                : BillStatus.UNPAID;

        List<BillLine> billLines = lines.stream()
                .map(l -> new BillLine(
                        l.orderId(),
                        l.orderItemId(),
                        l.itemNameSnapshot(),
                        l.quantity(),
                        l.unitPriceSnapshot(),
                        l.lineTotalSnapshot()
                ))
                .toList();

        bill.applyCalculation(
                calc.subtotal(),
                calc.discountAmount(),
                calc.serviceCharge(),
                calc.taxAmount(),
                calc.roundingAdjustment(),
                calc.totalAmount(),
                nextStatus,
                billLines
        );

        Bill saved = billRepository.save(bill);

        if (nextStatus == BillStatus.SETTLED_ZERO || actorStaffId != null) {
            auditService.record(
                    actorStaffId != null ? ActorType.STAFF : ActorType.SYSTEM,
                    actorStaffId,
                    nextStatus == BillStatus.SETTLED_ZERO ? "BILL_SETTLED_ZERO" : "BILL_RECALCULATED",
                    "Bill",
                    String.valueOf(saved.getId()),
                    null,
                    "{\"totalAmount\":" + saved.getTotalAmount() + ",\"billVersion\":" + saved.getBillVersion() + "}",
                    nextStatus == BillStatus.SETTLED_ZERO ? "Zero-value session settled" : "Combined bill recalculated"
            );
        }
        return saved;
    }
}

