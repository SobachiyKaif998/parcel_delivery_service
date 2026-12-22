package com.example.parceldelivery.service;

import com.example.parceldelivery.cache.DeliveryCache.StepCommitted;
import com.example.parceldelivery.dto.request.*;
import com.example.parceldelivery.dto.response.*;
import com.example.parceldelivery.entity.*;
import com.example.parceldelivery.events.ParcelEvent;
import com.example.parceldelivery.exception.*;
import com.example.parceldelivery.repository.*;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DeliveryService {
    private final DeliveryRepository repository;
    private final IntakeRepository intake;
    private final ApplicationEventPublisher events;
    private final TrackingRecordRepository tracking;
    private final ParcelService parcels;
    private final DeliveryRouteService routes;

    public DeliveryService(DeliveryRepository repository, TrackingRecordRepository tracking,
            ParcelService parcels, DeliveryRouteService routes, ApplicationEventPublisher events, IntakeRepository intake) {
        this.intake = intake;
        this.events = events;
        this.repository = repository;
        this.tracking = tracking;
        this.parcels = parcels;
        this.routes = routes;
    }

    @Transactional(readOnly = true)
    public List<IntakeResponse> intake(Long parcelId, int limit) {
        return intake.find(parcelId, limit);
    }

    @Transactional
    public DeliveryResponse create(DeliveryCreateRequest request) {
        ParcelResponse parcel = parcels.forUpdate(request.parcelId());
        RouteResponse route = routes.forUpdate(request.routeId());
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

        Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);
        LocalDate estimated = LocalDate.ofInstant(now, ZoneOffset.UTC).plusDays(route.estimatedDays());
        Delivery delivery = new Delivery(null, parcel.id(), route.id(), now,
                null, estimated, null, ParcelStatus.ACCEPTED);
        return persistStep(delivery, ParcelStatus.REGISTERED, parcel.senderCity(), "Accepted for delivery", now);
    }

    @Transactional(readOnly = true)
    public DeliveryResponse getById(Long id) {
        return toResponse(requireDelivery(id));
    }

    @Transactional(readOnly = true)
    public List<DeliveryResponse> getAll(ParcelStatus status, Long parcelId, Long routeId) {
        return repository.search(status, parcelId, routeId).stream().map(this::toResponse).toList();
    }

    @Transactional
    public DeliveryResponse updateStatus(Long id, DeliveryStatusUpdateRequest request) {
        Delivery old = repository.lockById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Delivery not found: " + id));
        ParcelStatus next = parseStatus(request.status());
        if (request.location() == null || request.location().isBlank() || request.location().length() > 200
                || (request.description() != null && request.description().length() > 500)) {
            throw new InvalidRequestException("Invalid tracking location or description");
        }
        if (!old.status().canTransitionTo(next)) {
            throw new BusinessConflictException("Invalid delivery status transition: " + old.status() + " -> " + next);
        }
        ParcelResponse parcel = parcels.forUpdate(old.parcelId());
        if (parcel.status() != old.status()) {
            throw new BusinessConflictException("Parcel and delivery statuses are inconsistent");
        }
        Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);
        ParcelStatus previous = old.status();
        old.advance(next, now);
        return persistStep(old, previous, request.location().strip(),
                description(request.description()), now);
    }

    // Both entry points hold the required locks and start a transaction before reaching this step.
    private DeliveryResponse persistStep(Delivery next, ParcelStatus expected,
            String location, String details, Instant now) {
        Delivery saved = repository.save(next);
        parcels.updateStatus(saved.parcelId(), expected, saved.status());
        tracking.save(new TrackingRecord(null, saved.id(), saved.status(), location, details, now));
        events.publishEvent(new StepCommitted(saved.id()));
        if (saved.status() == ParcelStatus.DELIVERED) {
            events.publishEvent(ParcelEvent.delivered(saved.parcelId(), saved.id(), now));
        }
        return toResponse(saved);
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
