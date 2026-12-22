package com.example.parceldelivery.dto.response;

import com.example.parceldelivery.entity.ParcelStatus;
import java.time.Instant;

public record TrackingRecordResponse(
    Long id, Long deliveryId, ParcelStatus status,
    String location, String description, Instant timestamp
) {}

