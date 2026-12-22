package com.example.parceldelivery.entity;

import java.time.Instant;
import java.time.LocalDate;

/** Immutable snapshot of the delivery. */
public record Delivery(
    Long id, Long parcelId, Long routeId, Instant createdAt,
    Instant dispatchedAt, LocalDate estimatedDeliveryDate, Instant deliveredAt,
    ParcelStatus status
) {
    public Delivery withStatus(ParcelStatus next, Instant timestamp) {
        return new Delivery(id, parcelId, routeId, createdAt,
                next == ParcelStatus.IN_TRANSIT ? timestamp : dispatchedAt,
                estimatedDeliveryDate,
                next == ParcelStatus.DELIVERED ? timestamp : deliveredAt, next);
    }
}

