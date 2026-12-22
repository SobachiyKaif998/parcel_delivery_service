package com.example.parceldelivery.entity;

import java.time.Instant;

public record TrackingRecord(
    Long id, Long deliveryId, ParcelStatus status,
    String location, String description, Instant timestamp
) {}

