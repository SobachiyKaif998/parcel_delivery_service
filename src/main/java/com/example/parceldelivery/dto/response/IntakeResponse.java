package com.example.parceldelivery.dto.response;

import java.time.Instant;

public record IntakeResponse(Long parcelId, String senderCity, String recipientCity,
                             Instant registeredAt, Instant receivedAt) {}
