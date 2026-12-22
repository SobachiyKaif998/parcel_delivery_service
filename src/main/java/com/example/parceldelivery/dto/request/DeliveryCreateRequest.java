package com.example.parceldelivery.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record DeliveryCreateRequest(
    @NotNull @Positive Long parcelId,
    @NotNull @Positive Long routeId
) {}

