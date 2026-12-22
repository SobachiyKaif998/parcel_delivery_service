package com.example.parceldelivery.controller;

import com.example.parceldelivery.cache.DeliveryCache;
import com.example.parceldelivery.dto.response.TrackingRecordResponse;
import com.example.parceldelivery.dto.response.TrackingResponse;
import com.example.parceldelivery.service.TrackingService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class TrackingController {
    private final TrackingService service;
    private final DeliveryCache cache;

    public TrackingController(TrackingService service, DeliveryCache cache) {
        this.service = service;
        this.cache = cache;
    }

    @GetMapping("/deliveries/{id}/history")
    public List<TrackingRecordResponse> history(@PathVariable @Positive Long id,
            @RequestParam(defaultValue = "0") @PositiveOrZero Long afterId,
            @RequestParam(defaultValue = "20") @Positive @Max(100) int limit) {
        return service.history(id, afterId, limit);
    }

    @GetMapping("/parcels/{id}/tracking")
    public ResponseEntity<TrackingResponse> getByParcelId(@PathVariable @Positive Long id) {
        return cache.history(id, () -> service.getByParcelId(id));
    }

    @GetMapping("/tracking/{trackingNumber}")
    public ResponseEntity<TrackingResponse> getByTrackingNumber(@PathVariable @NotBlank @Size(max = 100) String trackingNumber) {
        return cache.history(trackingNumber, () -> service.getByTrackingNumber(trackingNumber));
    }
}

