package com.example.parceldelivery.controller;

import com.example.parceldelivery.dto.request.*;
import com.example.parceldelivery.dto.response.DeliveryResponse;
import com.example.parceldelivery.entity.ParcelStatus;
import com.example.parceldelivery.service.DeliveryService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/deliveries")
public class DeliveryController {
    private final DeliveryService service;

    public DeliveryController(DeliveryService service) { this.service = service; }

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

    @GetMapping("/{id}")
    public DeliveryResponse getById(@PathVariable @Positive Long id) { return service.getById(id); }

    @PatchMapping("/{id}/status")
    public DeliveryResponse updateStatus(@PathVariable @Positive Long id,
            @Valid @RequestBody DeliveryStatusUpdateRequest request) {
        return service.updateStatus(id, request);
    }
}

