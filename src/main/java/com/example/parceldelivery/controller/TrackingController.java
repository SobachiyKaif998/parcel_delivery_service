package com.example.parceldelivery.controller;

import com.example.parceldelivery.dto.response.TrackingResponse;
import com.example.parceldelivery.service.TrackingService;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class TrackingController {
    private final TrackingService service;

    public TrackingController(TrackingService service) { this.service = service; }

    @GetMapping("/parcels/{id}/tracking")
    public TrackingResponse getByParcelId(@PathVariable @Positive Long id) {
        return service.getByParcelId(id);
    }

    @GetMapping("/tracking/{trackingNumber}")
    public TrackingResponse getByTrackingNumber(@PathVariable @NotBlank @Size(max = 100) String trackingNumber) {
        return service.getByTrackingNumber(trackingNumber);
    }
}

