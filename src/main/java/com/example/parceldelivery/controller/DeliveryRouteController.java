package com.example.parceldelivery.controller;

import com.example.parceldelivery.cache.CatalogCache;
import com.example.parceldelivery.dto.request.*;
import com.example.parceldelivery.dto.response.RouteResponse;
import com.example.parceldelivery.service.DeliveryRouteService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/routes")
public class DeliveryRouteController {
    private final DeliveryRouteService service;
    private final CatalogCache cache;

    public DeliveryRouteController(DeliveryRouteService service, CatalogCache cache) {
        this.service = service;
        this.cache = cache;
    }

    @PostMapping
    public ResponseEntity<RouteResponse> create(@Valid @RequestBody RouteCreateRequest request) {
        RouteResponse result = service.create(request);
        return ResponseEntity.created(URI.create("/api/routes/" + result.id())).body(result);
    }

    @GetMapping
    public List<RouteResponse> getAll(@RequestParam(required = false) String originCity,
            @RequestParam(required = false) String destinationCity, @RequestParam(required = false) Boolean active) {
        return service.getAll(originCity, destinationCity, active);
    }

    @GetMapping("/{id}")
    public ResponseEntity<RouteResponse> getById(@PathVariable @Positive Long id) {
        return cache.route(id, () -> service.getById(id));
    }

    @PutMapping("/{id}")
    public RouteResponse update(@PathVariable @Positive Long id, @Valid @RequestBody RouteUpdateRequest request) {
        return service.update(id, request);
    }
}
