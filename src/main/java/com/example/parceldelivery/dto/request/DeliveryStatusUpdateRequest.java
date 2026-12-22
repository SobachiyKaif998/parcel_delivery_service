package com.example.parceldelivery.dto.request;

import jakarta.validation.constraints.*;

// Validate textual enum names, including rejecting numeric ordinals in JSON.
public record DeliveryStatusUpdateRequest(
    @NotBlank @Pattern(regexp = "REGISTERED|ACCEPTED|IN_TRANSIT|OUT_FOR_DELIVERY|DELIVERED|CANCELLED") String status,
    @NotBlank @Size(max = 200) String location,
    @Size(max = 500) String description
) {}

