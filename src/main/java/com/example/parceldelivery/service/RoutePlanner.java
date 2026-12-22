package com.example.parceldelivery.service;

import com.example.parceldelivery.dto.response.RouteResponse;
import com.example.parceldelivery.entity.ParcelStatus;
import com.example.parceldelivery.exception.BusinessConflictException;
import java.time.*;
import org.springframework.stereotype.Service;
import reactor.core.publisher.*;

@Service
public class RoutePlanner {
    public record Option(Long routeId, String name, int days, LocalDate estimatedDeliveryDate) {}
    public record Plan(Long parcelId, boolean available, Option fastest) {}

    private final ParcelService parcels;
    private final DeliveryRouteService routes;

    public RoutePlanner(ParcelService parcels, DeliveryRouteService routes) {
        this.parcels = parcels;
        this.routes = routes;
    }

    public Flux<Option> options(Long parcelId, int limit) {
        return DbReads.run(() -> parcels.getById(parcelId))
                .flatMap(p -> {
                    if (p.status() != ParcelStatus.REGISTERED) {
                        return Mono.error(new BusinessConflictException("Parcel is no longer available for planning"));
                    }
                    return DbReads.run(() -> routes.suitable(p, limit));
                })
                .flatMapMany(rows -> {
                    LocalDate today = LocalDate.now(ZoneOffset.UTC);
                    return Flux.fromIterable(rows).map(route -> option(route, today));
                });
    }

    public Mono<Plan> fastest(Long parcelId) {
        return options(parcelId, 1).next()
                .map(route -> new Plan(parcelId, true, route))
                .defaultIfEmpty(new Plan(parcelId, false, null));
    }

    private Option option(RouteResponse route, LocalDate now) {
        return new Option(route.id(), route.name(), route.estimatedDays(), now.plusDays(route.estimatedDays()));
    }
}
