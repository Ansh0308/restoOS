package com.restoos.reporting.service;

import com.restoos.billing.domain.Bill;
import com.restoos.billing.domain.BillStatus;
import com.restoos.billing.service.BillService;
import com.restoos.dining.domain.TableSession;
import com.restoos.dining.service.TableSessionService;
import com.restoos.service.domain.ServiceRequest;
import com.restoos.service.domain.ServiceRequestStatus;
import com.restoos.service.repository.ServiceRequestRepository;
import com.restoos.shared.contract.OrderContract;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Aggregates real-time operational snapshot for OWN-02 Live Operations Dashboard (FR-022).
 */
@Service
public class LiveOpsService {

    private final TableSessionService tableSessionService;
    private final OrderContract orderContract;
    private final ServiceRequestRepository serviceRequestRepository;
    private final BillService billService;

    public LiveOpsService(
            TableSessionService tableSessionService,
            OrderContract orderContract,
            ServiceRequestRepository serviceRequestRepository,
            BillService billService
    ) {
        this.tableSessionService = tableSessionService;
        this.orderContract = orderContract;
        this.serviceRequestRepository = serviceRequestRepository;
        this.billService = billService;
    }

    @Transactional(readOnly = true)
    public LiveOpsSnapshot getSnapshot() {
        List<TableSession> activeSessions = tableSessionService.listActiveSessions();

        Map<String, Long> orderStateCounts = new LinkedHashMap<>();
        orderStateCounts.put("PLACED", 0L);
        orderStateCounts.put("ACCEPTED", 0L);
        orderStateCounts.put("PREPARING", 0L);
        orderStateCounts.put("READY", 0L);
        orderStateCounts.put("SERVED", 0L);

        for (TableSession session : activeSessions) {
            List<OrderContract.OrderView> orders = orderContract.findOrdersBySession(session.getId());
            for (OrderContract.OrderView order : orders) {
                if (orderStateCounts.containsKey(order.status())) {
                    orderStateCounts.merge(order.status(), 1L, Long::sum);
                }
            }
        }

        List<ServiceRequest> pendingCalls = serviceRequestRepository.findByStatusInOrderByCreatedAtAsc(
                List.of(ServiceRequestStatus.PENDING, ServiceRequestStatus.ACKNOWLEDGED));

        List<Bill> openBills = billService.listAllBills().stream()
                .filter(b -> b.getStatus() == BillStatus.UNPAID || b.getStatus() == BillStatus.PAYMENT_PENDING)
                .toList();

        return new LiveOpsSnapshot(
                activeSessions.size(),
                orderStateCounts,
                pendingCalls.size(),
                openBills.size(),
                activeSessions,
                pendingCalls,
                openBills
        );
    }

    public record LiveOpsSnapshot(
            int activeTableSessionsCount,
            Map<String, Long> orderStateCounts,
            int pendingWaiterCallsCount,
            int openBillsCount,
            List<TableSession> activeSessions,
            List<ServiceRequest> pendingCalls,
            List<Bill> openBills
    ) {
    }
}

