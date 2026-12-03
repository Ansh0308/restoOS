package com.restoos.notification;

import com.restoos.shared.event.BillPaidEvent;
import com.restoos.shared.event.DeliveryClaimedEvent;
import com.restoos.shared.event.ItemReadyEvent;
import com.restoos.shared.event.OrderPlacedEvent;
import com.restoos.shared.event.OrderStatusChangedEvent;
import com.restoos.shared.event.ServiceRequestEvent;
import com.restoos.shared.event.SessionRevokedEvent;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.Map;

/**
 * Broadcasts STOMP notifications strictly AFTER_COMMIT so rolled-back DB transactions never emit alerts (ADR-007).
 */
@Component
public class StompNotificationListener {

    private final SimpMessagingTemplate messagingTemplate;

    public StompNotificationListener(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onOrderPlaced(OrderPlacedEvent event) {
        RealtimeNotificationMessage msg = new RealtimeNotificationMessage(
                "ORDER_PLACED",
                event.tableSessionId(),
                event.orderId(),
                "PLACED",
                event.occurredAt(),
                Map.of("tableId", event.tableId(), "totalAmount", event.totalAmount())
        );
        messagingTemplate.convertAndSend("/topic/kitchen", msg);
        messagingTemplate.convertAndSend("/topic/owner", msg);
        messagingTemplate.convertAndSend("/topic/session/" + event.tableSessionId(), msg);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onOrderStatusChanged(OrderStatusChangedEvent event) {
        RealtimeNotificationMessage msg = new RealtimeNotificationMessage(
                "ORDER_STATUS_CHANGED",
                event.tableSessionId(),
                event.orderId(),
                event.newStatus(),
                event.occurredAt(),
                Map.of("previousStatus", event.previousStatus(), "tableId", event.tableId())
        );
        messagingTemplate.convertAndSend("/topic/session/" + event.tableSessionId(), msg);
        messagingTemplate.convertAndSend("/topic/kitchen", msg);
        messagingTemplate.convertAndSend("/topic/waiter", msg);
        messagingTemplate.convertAndSend("/topic/owner", msg);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onItemReady(ItemReadyEvent event) {
        RealtimeNotificationMessage msg = new RealtimeNotificationMessage(
                "ORDER_ITEM_READY",
                event.tableSessionId(),
                event.orderItemId(),
                "READY",
                event.occurredAt(),
                Map.of("orderId", event.orderId(), "itemName", event.itemName(), "tableId", event.tableId())
        );
        messagingTemplate.convertAndSend("/topic/waiter", msg);
        messagingTemplate.convertAndSend("/topic/session/" + event.tableSessionId(), msg);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onDeliveryClaimed(DeliveryClaimedEvent event) {
        RealtimeNotificationMessage msg = new RealtimeNotificationMessage(
                "DELIVERY_CLAIMED",
                event.tableSessionId(),
                event.deliveryClaimId(),
                "CLAIMED",
                event.occurredAt(),
                Map.of("orderId", event.orderId(), "waiterId", event.waiterId())
        );
        messagingTemplate.convertAndSend("/topic/waiter", msg);
        messagingTemplate.convertAndSend("/topic/session/" + event.tableSessionId(), msg);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onServiceRequest(ServiceRequestEvent event) {
        RealtimeNotificationMessage msg = new RealtimeNotificationMessage(
                "SERVICE_REQUEST_UPDATED",
                event.tableSessionId(),
                event.serviceRequestId(),
                event.status(),
                event.occurredAt(),
                Map.of("requestType", event.requestType(), "tableId", event.tableId())
        );
        messagingTemplate.convertAndSend("/topic/waiter", msg);
        messagingTemplate.convertAndSend("/topic/session/" + event.tableSessionId(), msg);
        messagingTemplate.convertAndSend("/topic/owner", msg);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onBillPaid(BillPaidEvent event) {
        RealtimeNotificationMessage msg = new RealtimeNotificationMessage(
                "BILL_PAID",
                event.tableSessionId(),
                event.billId(),
                "PAID",
                event.occurredAt(),
                Map.of("paidAmount", event.paidAmount(), "paymentMethod", event.paymentMethod())
        );
        messagingTemplate.convertAndSend("/topic/session/" + event.tableSessionId(), msg);
        messagingTemplate.convertAndSend("/topic/owner", msg);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onSessionRevoked(SessionRevokedEvent event) {
        RealtimeNotificationMessage msg = new RealtimeNotificationMessage(
                "SESSION_REVOKED",
                event.tableSessionId(),
                event.revokedCustomerSessionId(),
                event.reason(),
                event.occurredAt(),
                Map.of()
        );
        messagingTemplate.convertAndSend("/topic/session/" + event.tableSessionId(), msg);
        messagingTemplate.convertAndSend("/topic/owner", msg);
    }
}

