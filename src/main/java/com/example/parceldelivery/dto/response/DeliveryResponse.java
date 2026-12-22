package com.example.parceldelivery.dto.response;

import com.example.parceldelivery.entity.ParcelStatus;
import java.time.Instant;
import java.time.LocalDate;

public record DeliveryResponse(
    Long id, Long parcelId, Long routeId, Instant createdAt,
    Instant dispatchedAt, LocalDate estimatedDeliveryDate, Instant deliveredAt,
    ParcelStatus status
) {}

