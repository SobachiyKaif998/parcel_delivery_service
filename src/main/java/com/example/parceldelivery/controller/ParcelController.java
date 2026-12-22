package com.example.parceldelivery.controller;

import com.example.parceldelivery.cache.CatalogCache;
import com.example.parceldelivery.dto.request.*;
import com.example.parceldelivery.dto.response.ParcelResponse;
import com.example.parceldelivery.entity.ParcelStatus;
import com.example.parceldelivery.service.ParcelService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/parcels")
public class ParcelController {
    private final ParcelService service;
    private final CatalogCache cache;

    public ParcelController(ParcelService service, CatalogCache cache) {
        this.service = service;
        this.cache = cache;
    }

    @PostMapping
    public ResponseEntity<ParcelResponse> create(@Valid @RequestBody ParcelCreateRequest request) {
        ParcelResponse result = service.create(request);
        return ResponseEntity.created(URI.create("/api/parcels/" + result.id())).body(result);
    }

    @GetMapping
    public List<ParcelResponse> getAll(@RequestParam(required = false) ParcelStatus status,
            @RequestParam(required = false) String senderCity, @RequestParam(required = false) String recipientCity) {
        return service.getAll(status, senderCity, recipientCity);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ParcelResponse> getById(@PathVariable @Positive Long id) {
        return cache.parcel(id, () -> service.getById(id));
    }

    @PutMapping("/{id}")
    public ParcelResponse update(@PathVariable @Positive Long id, @Valid @RequestBody ParcelUpdateRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable @Positive Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
