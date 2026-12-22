package com.example.parceldelivery.service;

import com.example.parceldelivery.config.BusinessOperationLock;
import com.example.parceldelivery.dto.request.*;
import com.example.parceldelivery.dto.response.*;
import com.example.parceldelivery.entity.*;
import com.example.parceldelivery.exception.*;
import com.example.parceldelivery.repository.*;
import org.springframework.stereotype.Service;
import java.time.*;
import java.util.List;

@Service
public class DeliveryService {
    private final DeliveryRepository repository;
    private final TrackingRecordRepository tracking;
    private final ParcelService parcels;
    private final DeliveryRouteService routes;
    private final BusinessOperationLock lock;

    public DeliveryService(DeliveryRepository repository, TrackingRecordRepository tracking,
            ParcelService parcels, DeliveryRouteService routes, BusinessOperationLock lock) {
        this.repository = repository;
        this.tracking = tracking;
        this.parcels = parcels;
        this.routes = routes;
        this.lock = lock;
    }

    public DeliveryResponse create(DeliveryCreateRequest request) {
        return lock.execute(() -> {
            ParcelResponse parcel = parcels.getById(request.parcelId());
            RouteResponse route = routes.getById(request.routeId());
            if (parcel.status() != ParcelStatus.REGISTERED
                    || repository.findByParcelId(parcel.id()).isPresent()) {
                throw new BusinessConflictException("Parcel already has a delivery or cannot be accepted");
            }
            if (!route.active()) {
                throw new BusinessConflictException("Route is inactive");
            }
            if (!parcel.senderCity().equalsIgnoreCase(route.originCity())
                    || !parcel.recipientCity().equalsIgnoreCase(route.destinationCity())) {
                throw new BusinessConflictException("Parcel cities do not match route endpoints");
            }
            if (parcel.weight().compareTo(route.maxWeight()) > 0) {
                throw new BusinessConflictException("Parcel exceeds route maximum weight");
            }

            Instant now = Instant.now();
            LocalDate estimated = LocalDate.ofInstant(now, ZoneOffset.UTC).plusDays(route.estimatedDays());
            Delivery delivery = new Delivery(repository.nextId(), parcel.id(), route.id(), now,
                    null, estimated, null, ParcelStatus.ACCEPTED);
            TrackingRecord first = new TrackingRecord(tracking.nextId(), delivery.id(),
                    ParcelStatus.ACCEPTED, parcel.senderCity(), "Accepted for delivery", now);

            // Validate and prepare before writes; lock is NOT a database transaction.
            parcels.updateStatus(parcel.id(), ParcelStatus.REGISTERED, ParcelStatus.ACCEPTED);
            repository.save(delivery);
            tracking.save(first);
            return toResponse(delivery);
        });
    }

    public DeliveryResponse getById(Long id) {
        return lock.execute(() -> toResponse(requireDelivery(id)));
    }

    public List<DeliveryResponse> getAll(ParcelStatus status, Long parcelId, Long routeId) {
        return lock.execute(() -> repository.findAll().stream()
                .filter(d -> status == null || d.status() == status)
                .filter(d -> parcelId == null || d.parcelId().equals(parcelId))
                .filter(d -> routeId == null || d.routeId().equals(routeId))
                .map(this::toResponse).toList());
    }

    public DeliveryResponse updateStatus(Long id, DeliveryStatusUpdateRequest request) {
        return lock.execute(() -> {
            Delivery old = requireDelivery(id);
            ParcelStatus next = parseStatus(request.status());
            if (request.location() == null || request.location().isBlank() || request.location().length() > 200
                    || (request.description() != null && request.description().length() > 500)) {
                throw new InvalidRequestException("Invalid tracking location or description");
            }
            if (!old.status().canTransitionTo(next)) {
                throw new BusinessConflictException("Invalid delivery status transition: " + old.status() + " -> " + next);
            }
            ParcelResponse parcel = parcels.getById(old.parcelId());
            if (parcel.status() != old.status()) {
                throw new BusinessConflictException("Parcel and delivery statuses are inconsistent");
            }
            Instant now = Instant.now();
            Delivery updated = old.withStatus(next, now);
            TrackingRecord record = new TrackingRecord(tracking.nextId(), old.id(), next,
                    request.location().strip(), description(request.description()), now);

            parcels.updateStatus(old.parcelId(), old.status(), next);
            repository.save(updated);
            tracking.save(record);
            return toResponse(updated);
        });
    }

    private ParcelStatus parseStatus(String value) {
        if (value == null) throw new InvalidRequestException("Status is required");
        try {
            return ParcelStatus.valueOf(value);
        } catch (IllegalArgumentException ex) {
            throw new InvalidRequestException("Unknown delivery status");
        }
    }

    private String description(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    private Delivery requireDelivery(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Delivery not found: " + id));
    }

    private DeliveryResponse toResponse(Delivery d) {
        return new DeliveryResponse(d.id(), d.parcelId(), d.routeId(), d.createdAt(),
                d.dispatchedAt(), d.estimatedDeliveryDate(), d.deliveredAt(), d.status());
    }
}

