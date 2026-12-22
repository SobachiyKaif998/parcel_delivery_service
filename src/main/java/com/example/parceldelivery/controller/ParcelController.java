package com.example.parceldelivery.controller;

import com.example.parceldelivery.dto.request.ParcelCreateRequest;
import com.example.parceldelivery.dto.request.ParcelUpdateRequest;
import com.example.parceldelivery.dto.response.ParcelResponse;
import com.example.parceldelivery.entity.ParcelStatus;
import com.example.parceldelivery.service.ParcelService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/parcels")
public class ParcelController {
    private final ParcelService service;

    public ParcelController(ParcelService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<ParcelResponse> create(@Valid @RequestBody ParcelCreateRequest request) {
        ParcelResponse result = service.create(request);
        return ResponseEntity.created(URI.create("/api/parcels/" + result.id())).body(result);
    }

    @GetMapping
    public List<ParcelResponse> getAll(
            @RequestParam(required = false) ParcelStatus status,
            @RequestParam(required = false) String senderCity,
            @RequestParam(required = false) String recipientCity) {
        return service.getAll(status, senderCity, recipientCity);
    }

    @GetMapping("/{id}")
    public ParcelResponse getById(@PathVariable @Positive Long id) {
        return service.getById(id);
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
