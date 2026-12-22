package com.example.parceldelivery.controller;

import com.example.parceldelivery.dto.request.RouteCreateRequest;
import com.example.parceldelivery.dto.request.RouteUpdateRequest;
import com.example.parceldelivery.dto.response.RouteResponse;
import com.example.parceldelivery.service.DeliveryRouteService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.ResponseEntity;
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
@RequestMapping("/api/routes")
public class DeliveryRouteController {
    private final DeliveryRouteService service;

    public DeliveryRouteController(DeliveryRouteService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<RouteResponse> create(@Valid @RequestBody RouteCreateRequest request) {
        RouteResponse result = service.create(request);
        return ResponseEntity.created(URI.create("/api/routes/" + result.id())).body(result);
    }

    @GetMapping
    public List<RouteResponse> getAll(
            @RequestParam(required = false) String originCity,
            @RequestParam(required = false) String destinationCity,
            @RequestParam(required = false) Boolean active) {
        return service.getAll(originCity, destinationCity, active);
    }

    @GetMapping("/{id}")
    public RouteResponse getById(@PathVariable @Positive Long id) {
        return service.getById(id);
    }

    @PutMapping("/{id}")
    public RouteResponse update(@PathVariable @Positive Long id, @Valid @RequestBody RouteUpdateRequest request) {
        return service.update(id, request);
    }
}
