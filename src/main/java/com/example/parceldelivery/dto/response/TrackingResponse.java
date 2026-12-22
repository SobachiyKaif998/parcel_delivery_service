package com.example.parceldelivery.dto.response;

import com.example.parceldelivery.entity.ParcelStatus;
import java.time.LocalDate;
import java.util.List;

// Does not expose sender/recipient names, phones or street addresses.
public record TrackingResponse(
    Long parcelId, String trackingNumber, Long deliveryId, ParcelStatus status,
    LocalDate estimatedDeliveryDate, List<TrackingRecordResponse> history
) {}

