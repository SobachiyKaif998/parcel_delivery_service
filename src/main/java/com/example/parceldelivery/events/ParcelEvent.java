package com.example.parceldelivery.events;

import java.time.Instant;
import java.util.UUID;

public record ParcelEvent(int version, UUID eventId, String type, Long parcelId,
                          Long deliveryId, Instant occurredAt) {
    public static final String REGISTERED = "ParcelRegistered";
    public static final String DELIVERED = "ParcelDelivered";
    public static final String REGISTRATIONS = "parcel.registered.v1";
    public static final String COMPLETIONS = "parcel.delivered.v1";

    public ParcelEvent {
        if (version != 1 || eventId == null || parcelId == null || parcelId < 1 || occurredAt == null
                || !(REGISTERED.equals(type) && deliveryId == null
                    || DELIVERED.equals(type) && deliveryId != null && deliveryId > 0)) {
            throw new IllegalArgumentException("Invalid parcel event");
        }
    }

    public static ParcelEvent delivered(Long parcelId, Long deliveryId, Instant time) {
        return new ParcelEvent(1, UUID.randomUUID(), DELIVERED, parcelId, deliveryId, time);
    }

    public static ParcelEvent registered(Long id, Instant time) {
        return new ParcelEvent(1, UUID.randomUUID(), REGISTERED, id, null, time);
    }
}
