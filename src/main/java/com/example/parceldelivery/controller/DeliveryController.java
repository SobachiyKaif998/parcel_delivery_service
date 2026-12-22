package com.example.parceldelivery.controller;

import com.example.parceldelivery.cache.DeliveryCache;
import com.example.parceldelivery.dto.request.*;
import com.example.parceldelivery.dto.response.DeliveryResponse;
import com.example.parceldelivery.dto.response.IntakeResponse;
import com.example.parceldelivery.entity.ParcelStatus;
import com.example.parceldelivery.service.DeliveryService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Positive;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/deliveries")
public class DeliveryController {
    private final DeliveryService service;
    private final DeliveryCache cache;

    public DeliveryController(DeliveryService service, DeliveryCache cache) {
        this.service = service;
        this.cache = cache;
    }

    @PostMapping
    public ResponseEntity<DeliveryResponse> create(@Valid @RequestBody DeliveryCreateRequest request) {
        DeliveryResponse result = service.create(request);
        return ResponseEntity.created(URI.create("/api/deliveries/" + result.id())).body(result);
    }

    @GetMapping
    public List<DeliveryResponse> getAll(@RequestParam(required = false) ParcelStatus status,
            @RequestParam(required = false) @Positive Long parcelId,
            @RequestParam(required = false) @Positive Long routeId) {
        return service.getAll(status, parcelId, routeId);
    }

    @GetMapping("/intake")
    public List<IntakeResponse> intake(@RequestParam(required = false) @Positive Long parcelId,
            @RequestParam(defaultValue = "30") @Positive @Max(100) int limit) {
        return service.intake(parcelId, limit);
    }

    @GetMapping("/{id}")
    public ResponseEntity<DeliveryResponse> getById(@PathVariable @Positive Long id) {
        return cache.delivery(id, () -> service.getById(id));
    }

    @PatchMapping("/{id}/status")
    public DeliveryResponse updateStatus(@PathVariable @Positive Long id,
            @Valid @RequestBody DeliveryStatusUpdateRequest request) {
        return service.updateStatus(id, request);
    }
}

