package com.example.parceldelivery.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "deliveries")
public class Delivery {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long parcelId;
    private Long routeId;
    private Instant createdAt;
    private Instant dispatchedAt;
    private LocalDate estimatedDeliveryDate;
    private Instant deliveredAt;
    @Enumerated(EnumType.STRING)
    private ParcelStatus status;

    protected Delivery() {}

    public Delivery(Long id, Long parcelId, Long routeId,
            Instant createdAt, Instant dispatchedAt, LocalDate estimatedDeliveryDate,
            Instant deliveredAt, ParcelStatus status) {
        this.id = id;
        this.parcelId = parcelId;
        this.routeId = routeId;
        this.createdAt = createdAt;
        this.dispatchedAt = dispatchedAt;
        this.estimatedDeliveryDate = estimatedDeliveryDate;
        this.deliveredAt = deliveredAt;
        this.status = status;
    }

    public Long id() { return id; }
    public Long parcelId() { return parcelId; }
    public Long routeId() { return routeId; }
    public Instant createdAt() { return createdAt; }
    public Instant dispatchedAt() { return dispatchedAt; }
    public LocalDate estimatedDeliveryDate() { return estimatedDeliveryDate; }
    public Instant deliveredAt() { return deliveredAt; }
    public ParcelStatus status() { return status; }

    public Delivery withStatus(ParcelStatus next, Instant timestamp) {
        return new Delivery(id, parcelId, routeId, createdAt,
                next == ParcelStatus.IN_TRANSIT ? timestamp : dispatchedAt,
                estimatedDeliveryDate,
                next == ParcelStatus.DELIVERED ? timestamp : deliveredAt, next);
    }
}
