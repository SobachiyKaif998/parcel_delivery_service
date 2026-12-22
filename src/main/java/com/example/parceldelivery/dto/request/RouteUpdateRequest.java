package com.example.parceldelivery.dto.request;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record RouteUpdateRequest(
        @NotBlank @Size(max = 120) String name,
        @NotBlank @Size(max = 100) String originCity,
        @NotBlank @Size(max = 100) String destinationCity,
        @Size(max = 500) String description,
        @NotNull @Positive Integer estimatedDays,
        @NotNull @Positive @Digits(integer = 6, fraction = 3) BigDecimal maxWeight,
        @NotNull Boolean active
) {}
