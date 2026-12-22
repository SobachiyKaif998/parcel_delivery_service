package com.example.parceldelivery.service;

import com.example.parceldelivery.cache.CatalogCache.RouteChanged;
import com.example.parceldelivery.dto.request.*;
import com.example.parceldelivery.dto.response.ParcelResponse;
import com.example.parceldelivery.dto.response.RouteResponse;
import com.example.parceldelivery.entity.DeliveryRoute;
import com.example.parceldelivery.exception.*;
import com.example.parceldelivery.repository.DeliveryRouteRepository;
import java.util.List;
import java.util.Locale;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DeliveryRouteService {
    private final DeliveryRouteRepository repository;
    private final ApplicationEventPublisher events;

    public DeliveryRouteService(DeliveryRouteRepository repository, ApplicationEventPublisher events) {
        this.events = events;
        this.repository = repository;
    }

    @Transactional
    public RouteResponse create(RouteCreateRequest request) {
        String origin = request.originCity().strip();
        String destination = request.destinationCity().strip();
        if (origin.equalsIgnoreCase(destination)) {
            throw new BusinessConflictException("Origin and destination must differ");
        }
        DeliveryRoute route = new DeliveryRoute(null, request.name().strip(),
                origin, destination, description(request.description()), request.estimatedDays(),
                request.maxWeight(), true);
        return save(route);
    }

    @Transactional(readOnly = true)
    public List<RouteResponse> getAll(String originCity, String destinationCity, Boolean active) {
        return repository.search(city(originCity), city(destinationCity), active).stream()
                .map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<RouteResponse> suitable(ParcelResponse parcel, int limit) {
        return repository.suitable(city(parcel.senderCity()), city(parcel.recipientCity()),
                        parcel.weight(), PageRequest.of(0, limit))
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public RouteResponse getById(Long id) {
        return toResponse(requireRoute(id));
    }

    @Transactional
    public RouteResponse update(Long id, RouteUpdateRequest request) {
        DeliveryRoute old = lockedRoute(id);
        if (!old.originCity().equalsIgnoreCase(request.originCity().strip())
                || !old.destinationCity().equalsIgnoreCase(request.destinationCity().strip())) {
            throw new BusinessConflictException("Route endpoints cannot be changed; create a new route");
        }
        DeliveryRoute updated = new DeliveryRoute(old.id(), request.name().strip(), old.originCity(),
                old.destinationCity(), description(request.description()), request.estimatedDays(),
                request.maxWeight(), request.active());
        return save(updated);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public RouteResponse forUpdate(Long id) {
        return toResponse(lockedRoute(id));
    }

    private DeliveryRoute lockedRoute(Long id) {
        return repository.lockById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Route not found: " + id));
    }

    private String city(String value) {
        return value == null ? null : value.strip().toLowerCase(Locale.ROOT);
    }

    private DeliveryRoute requireRoute(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Route not found: " + id));
    }

    private String description(String value) { return value == null ? null : value.strip(); }

    private RouteResponse save(DeliveryRoute value) {
        DeliveryRoute saved = repository.save(value);
        events.publishEvent(new RouteChanged(saved.id()));
        return toResponse(saved);
    }

    private RouteResponse toResponse(DeliveryRoute r) {
        return new RouteResponse(r.id(), r.name(), r.originCity(), r.destinationCity(), r.description(),
                r.estimatedDays(), r.maxWeight(), r.active());
    }
}
