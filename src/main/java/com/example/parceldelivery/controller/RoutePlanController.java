package com.example.parceldelivery.controller;

import com.example.parceldelivery.service.RoutePlanner;
import jakarta.validation.constraints.*;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.*;

@RestController
@RequestMapping("/api/reactive/parcels/{id}")
public class RoutePlanController {
    private final RoutePlanner planner;

    public RoutePlanController(RoutePlanner planner) { this.planner = planner; }

    @GetMapping("/plan")
    public Mono<RoutePlanner.Plan> plan(@PathVariable @Positive Long id) {
        return planner.fastest(id);
    }

    @GetMapping(value = "/routes", produces = MediaType.APPLICATION_NDJSON_VALUE)
    public Flux<RoutePlanner.Option> routes(@PathVariable @Positive Long id,
            @RequestParam(defaultValue = "10") @Positive @Max(50) int limit) {
        return planner.options(id, limit);
    }
}
