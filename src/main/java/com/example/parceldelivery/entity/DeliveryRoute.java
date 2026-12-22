package com.example.parceldelivery.entity;

import java.math.BigDecimal;

public record DeliveryRoute(
        Long id, String name, String originCity, String destinationCity,
        String description, Integer estimatedDays, BigDecimal maxWeight, boolean active
) {}
