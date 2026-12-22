package com.example.parceldelivery.dto.request;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ParcelUpdateRequest(
        @NotBlank @Size(max = 120) String senderName,
        @NotBlank @Pattern(regexp = "^\\+?[0-9]{7,15}$") String senderPhone,
        @NotBlank @Size(max = 100) String senderCity,
        @NotBlank @Size(max = 250) String senderAddress,
        @NotBlank @Size(max = 120) String recipientName,
        @NotBlank @Pattern(regexp = "^\\+?[0-9]{7,15}$") String recipientPhone,
        @NotBlank @Size(max = 100) String recipientCity,
        @NotBlank @Size(max = 250) String recipientAddress,
        @NotNull @Positive @Digits(integer = 6, fraction = 3) BigDecimal weight,
        @NotNull @Positive @Digits(integer = 6, fraction = 3) BigDecimal length,
        @NotNull @Positive @Digits(integer = 6, fraction = 3) BigDecimal width,
        @NotNull @Positive @Digits(integer = 6, fraction = 3) BigDecimal height
) {
    public ParcelCreateRequest asCreateRequest() {
        return new ParcelCreateRequest(senderName, senderPhone, senderCity, senderAddress,
                recipientName, recipientPhone, recipientCity, recipientAddress,
                weight, length, width, height);
    }
}
