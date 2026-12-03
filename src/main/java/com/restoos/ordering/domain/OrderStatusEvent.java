package com.restoos.ordering.domain;

import com.restoos.audit.ActorType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Append-only timeline event for an Order's state transitions.
 */
@Entity
@Table(name = "order_status_events")
public class OrderStatusEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @Enumerated(EnumType.STRING)
    @Column(name = "from_status", length = 32)
    private OrderStatus fromStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "to_status", nullable = false, length = 32)
    private OrderStatus toStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "actor_type", nullable = false, length = 32)
    private ActorType actorType;

    @Column(name = "actor_id")
    private Long actorId;

    @Column(name = "reason", length = 255)
    private String reason;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    protected OrderStatusEvent() {
    }

    public static OrderStatusEvent of(
            Long orderId,
            OrderStatus fromStatus,
            OrderStatus toStatus,
            ActorType actorType,
            Long actorId,
            String reason,
            Instant occurredAt
    ) {
        OrderStatusEvent evt = new OrderStatusEvent();
        evt.orderId = orderId;
        evt.fromStatus = fromStatus;
        evt.toStatus = toStatus;
        evt.actorType = actorType;
        evt.actorId = actorId;
        evt.reason = reason;
        evt.occurredAt = occurredAt;
        return evt;
    }

    public Long getId() {
        return id;
    }

    public Long getOrderId() {
        return orderId;
    }

    public OrderStatus getFromStatus() {
        return fromStatus;
    }

    public OrderStatus getToStatus() {
        return toStatus;
    }
}

