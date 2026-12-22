package com.example.parceldelivery.entity;

import java.math.BigDecimal;
import java.time.Instant;

public record Parcel(
        Long id, String trackingNumber,
        String senderName, String senderPhone, String senderCity, String senderAddress,
        String recipientName, String recipientPhone, String recipientCity, String recipientAddress,
        BigDecimal weight, BigDecimal length, BigDecimal width, BigDecimal height,
        ParcelStatus status, Instant createdAt
) {
    public Parcel withStatus(ParcelStatus next) {
        return new Parcel(id, trackingNumber,
                senderName, senderPhone, senderCity, senderAddress,
                recipientName, recipientPhone, recipientCity, recipientAddress,
                weight, length, width, height, next, createdAt);
    }
}
