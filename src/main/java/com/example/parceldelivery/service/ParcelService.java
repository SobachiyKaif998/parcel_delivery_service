package com.example.parceldelivery.service;

import com.example.parceldelivery.cache.CatalogCache.ParcelChanged;
import com.example.parceldelivery.dto.request.*;
import com.example.parceldelivery.dto.response.ParcelResponse;
import com.example.parceldelivery.entity.*;
import com.example.parceldelivery.events.ParcelEvent;
import com.example.parceldelivery.exception.*;
import com.example.parceldelivery.repository.ParcelRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ParcelService {
    private final ParcelRepository repository;
    private final ApplicationEventPublisher events;

    public ParcelService(ParcelRepository repository, ApplicationEventPublisher events) {
        this.events = events;
        this.repository = repository;
    }

    @Transactional
    public ParcelResponse create(ParcelCreateRequest request) {
        Parcel parcel = new Parcel(null, uniqueTrackingNumber(),
                request.senderName().strip(), request.senderPhone(), request.senderCity().strip(),
                request.senderAddress().strip(), request.recipientName().strip(), request.recipientPhone(),
                request.recipientCity().strip(), request.recipientAddress().strip(),
                request.weight(), request.length(), request.width(), request.height(),
                ParcelStatus.REGISTERED, Instant.now().truncatedTo(ChronoUnit.MICROS));
        ParcelResponse result = save(parcel);
        events.publishEvent(ParcelEvent.registered(result.id(), result.createdAt()));
        return result;
    }

    @Transactional(readOnly = true)
    public List<ParcelResponse> getAll(ParcelStatus status, String senderCity, String recipientCity) {
        return repository.search(status, city(senderCity), city(recipientCity)).stream()
                .map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public ParcelResponse getById(Long id) {
        return toResponse(requireParcel(id));
    }

    // Public Java contract for student 2; not exposed as an endpoint by this module.
    @Transactional(readOnly = true)
    public ParcelResponse getByTrackingNumber(String trackingNumber) {
        return toResponse(repository.findByTrackingNumber(trackingNumber.strip().toUpperCase(Locale.ROOT))
                .orElseThrow(() -> new ResourceNotFoundException("Parcel not found: " + trackingNumber)));
    }

    @Transactional
    public ParcelResponse update(Long id, ParcelUpdateRequest request) {
        Parcel old = lockedParcel(id);
        requireRegistered(old);
        Parcel updated = new Parcel(old.id(), old.trackingNumber(),
                request.senderName().strip(), request.senderPhone(), request.senderCity().strip(),
                request.senderAddress().strip(), request.recipientName().strip(), request.recipientPhone(),
                request.recipientCity().strip(), request.recipientAddress().strip(),
                request.weight(), request.length(), request.width(), request.height(),
                old.status(), old.createdAt());
        return save(updated);
    }

    @Transactional
    public void delete(Long id) {
        Parcel old = lockedParcel(id);
        requireRegistered(old);
        repository.delete(old);
        events.publishEvent(new ParcelChanged(id, old.trackingNumber()));
    }

    // Only the delivery module should call this method. No public REST status setter.
    @Transactional
    public ParcelResponse updateStatus(Long id, ParcelStatus expected, ParcelStatus next) {
        Parcel parcel = lockedParcel(id);
        if (parcel.status() != expected || !parcel.status().canTransitionTo(next)) {
            throw new BusinessConflictException("Invalid parcel status transition: "
                    + parcel.status() + " -> " + next);
        }
        return save(parcel.withStatus(next));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public ParcelResponse forUpdate(Long id) {
        return toResponse(lockedParcel(id));
    }

    private Parcel lockedParcel(Long id) {
        return repository.lockById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Parcel not found: " + id));
    }

    private String city(String value) {
        return value == null ? null : value.strip().toLowerCase(Locale.ROOT);
    }

    private Parcel requireParcel(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Parcel not found: " + id));
    }

    private void requireRegistered(Parcel parcel) {
        if (parcel.status() != ParcelStatus.REGISTERED) {
            throw new BusinessConflictException("Only REGISTERED parcels can be edited or deleted");
        }
    }

    private String uniqueTrackingNumber() {
        String number;
        do {
            number = "PD-" + UUID.randomUUID().toString().replace("-", "").toUpperCase(Locale.ROOT);
        } while (repository.findByTrackingNumber(number).isPresent());
        return number;
    }

    private BigDecimal number(BigDecimal value) {
        var normalized = value.stripTrailingZeros();
        return normalized.scale() < 0 ? normalized.setScale(0) : normalized;
    }

    private ParcelResponse save(Parcel value) {
        Parcel saved = repository.save(value);
        events.publishEvent(new ParcelChanged(saved.id(), saved.trackingNumber()));
        return toResponse(saved);
    }

    private ParcelResponse toResponse(Parcel p) {
        return new ParcelResponse(p.id(), p.trackingNumber(), p.senderName(), p.senderPhone(),
                p.senderCity(), p.senderAddress(), p.recipientName(), p.recipientPhone(),
                p.recipientCity(), p.recipientAddress(), number(p.weight()), number(p.length()), number(p.width()), number(p.height()),
                p.status(), p.createdAt());
    }
}
