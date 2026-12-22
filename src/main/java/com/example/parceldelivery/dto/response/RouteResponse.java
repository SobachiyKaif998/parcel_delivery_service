package com.example.parceldelivery.dto.response;

import com.example.parceldelivery.entity.DeliveryRoute;

import java.math.BigDecimal;

public record RouteResponse(
        Long id, String name, String originCity, String destinationCity,
        String description, Integer estimatedDays, BigDecimal maxWeight, boolean active
) {
    public static RouteResponse from(DeliveryRoute route) {
        return new RouteResponse(route.id(), route.name(), route.originCity(), route.destinationCity(),
                route.description(), route.estimatedDays(), route.maxWeight(), route.active());
    }
}
