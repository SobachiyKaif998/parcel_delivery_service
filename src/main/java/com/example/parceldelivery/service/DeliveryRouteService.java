package com.example.parceldelivery.service;

import com.example.parceldelivery.config.BusinessOperationLock;
import com.example.parceldelivery.dto.request.RouteCreateRequest;
import com.example.parceldelivery.dto.request.RouteUpdateRequest;
import com.example.parceldelivery.dto.response.RouteResponse;
import com.example.parceldelivery.entity.DeliveryRoute;
import com.example.parceldelivery.exception.BusinessConflictException;
import com.example.parceldelivery.exception.ResourceNotFoundException;
import com.example.parceldelivery.repository.DeliveryRouteRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DeliveryRouteService {
    private final DeliveryRouteRepository repository;
    private final BusinessOperationLock lock;

    public DeliveryRouteService(DeliveryRouteRepository repository, BusinessOperationLock lock) {
        this.repository = repository;
        this.lock = lock;
    }

    public RouteResponse create(RouteCreateRequest request) {
        String origin = request.originCity().strip();
        String destination = request.destinationCity().strip();
        if (origin.equalsIgnoreCase(destination)) {
            throw new BusinessConflictException("Origin and destination must be different cities");
        }
        return lock.execute(() -> {
            DeliveryRoute route = new DeliveryRoute(repository.nextId(), request.name().strip(),
                    origin, destination, request.description(), request.estimatedDays(), request.maxWeight(), true);
            return RouteResponse.from(repository.save(route));
        });
    }

    public List<RouteResponse> getAll(String originCity, String destinationCity, Boolean active) {
        return repository.findAll().stream()
                .filter(r -> originCity == null || r.originCity().equalsIgnoreCase(originCity.strip()))
                .filter(r -> destinationCity == null || r.destinationCity().equalsIgnoreCase(destinationCity.strip()))
                .filter(r -> active == null || r.active() == active)
                .map(RouteResponse::from)
                .toList();
    }

    public RouteResponse getById(Long id) {
        return repository.findById(id).map(RouteResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("Route " + id + " not found"));
    }

    public RouteResponse update(Long id, RouteUpdateRequest request) {
        return lock.execute(() -> {
            RouteResponse current = getById(id);
            if (!current.originCity().equalsIgnoreCase(request.originCity().strip())
                    || !current.destinationCity().equalsIgnoreCase(request.destinationCity().strip())) {
                throw new BusinessConflictException("Route endpoints cannot be changed");
            }
            DeliveryRoute updated = new DeliveryRoute(id, request.name().strip(),
                    current.originCity(), current.destinationCity(), request.description(),
                    request.estimatedDays(), request.maxWeight(), request.active());
            return RouteResponse.from(repository.save(updated));
        });
    }
}
