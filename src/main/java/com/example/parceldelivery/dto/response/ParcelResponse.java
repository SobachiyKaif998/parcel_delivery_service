package com.example.parceldelivery.dto.response;

import com.example.parceldelivery.entity.Parcel;
import com.example.parceldelivery.entity.ParcelStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record ParcelResponse(
        Long id, String trackingNumber,
        String senderName, String senderPhone, String senderCity, String senderAddress,
        String recipientName, String recipientPhone, String recipientCity, String recipientAddress,
        BigDecimal weight, BigDecimal length, BigDecimal width, BigDecimal height,
        ParcelStatus status, Instant createdAt
) {
    public static ParcelResponse from(Parcel p) {
        return new ParcelResponse(p.id(), p.trackingNumber(),
                p.senderName(), p.senderPhone(), p.senderCity(), p.senderAddress(),
                p.recipientName(), p.recipientPhone(), p.recipientCity(), p.recipientAddress(),
                p.weight(), p.length(), p.width(), p.height(), p.status(), p.createdAt());
    }
}
