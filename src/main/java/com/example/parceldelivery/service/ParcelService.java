package com.example.parceldelivery.service;

import com.example.parceldelivery.config.BusinessOperationLock;
import com.example.parceldelivery.dto.request.ParcelCreateRequest;
import com.example.parceldelivery.dto.request.ParcelUpdateRequest;
import com.example.parceldelivery.dto.response.ParcelResponse;
import com.example.parceldelivery.entity.Parcel;
import com.example.parceldelivery.entity.ParcelStatus;
import com.example.parceldelivery.exception.BusinessConflictException;
import com.example.parceldelivery.exception.ResourceNotFoundException;
import com.example.parceldelivery.repository.ParcelRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class ParcelService {
    private final ParcelRepository repository;
    private final BusinessOperationLock lock;

    public ParcelService(ParcelRepository repository, BusinessOperationLock lock) {
        this.repository = repository;
        this.lock = lock;
    }

    public ParcelResponse create(ParcelCreateRequest request) {
        return lock.execute(() -> {
            Long id = repository.nextId();
            String number = "PCL-" + id + "-" + UUID.randomUUID();
            return saveRegistered(id, number, Instant.now(), request);
        });
    }

    public ParcelResponse getById(Long id) {
        return ParcelResponse.from(requireParcel(id));
    }

    public ParcelResponse getByTrackingNumber(String trackingNumber) {
        return repository.findByTrackingNumber(trackingNumber.strip())
                .map(ParcelResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("Parcel not found"));
    }

    public List<ParcelResponse> getAll(ParcelStatus status, String senderCity, String recipientCity) {
        return repository.findAll().stream()
                .filter(p -> status == null || p.status() == status)
                .filter(p -> senderCity == null || p.senderCity().equalsIgnoreCase(senderCity.strip()))
                .filter(p -> recipientCity == null || p.recipientCity().equalsIgnoreCase(recipientCity.strip()))
                .map(ParcelResponse::from)
                .toList();
    }

    public ParcelResponse update(Long id, ParcelUpdateRequest request) {
        return lock.execute(() -> {
            Parcel current = requireParcel(id);
            requireRegistered(current);
            return saveRegistered(id, current.trackingNumber(), current.createdAt(), request.asCreateRequest());
        });
    }

    public void delete(Long id) {
        lock.execute(() -> {
            requireRegistered(requireParcel(id));
            repository.deleteById(id);
            return null;
        });
    }

    // Вызывается сервисом доставки. Клиент не может задать статус через PUT.
    public ParcelResponse updateStatus(Long id, ParcelStatus expected, ParcelStatus next) {
        return lock.execute(() -> {
            Parcel current = requireParcel(id);
            if (current.status() != expected || !current.status().canTransitionTo(next)) {
                throw new BusinessConflictException("Invalid status transition from " + current.status() + " to " + next);
            }
            return ParcelResponse.from(repository.save(current.withStatus(next)));
        });
    }

    private ParcelResponse saveRegistered(Long id, String number, Instant createdAt, ParcelCreateRequest r) {
        Parcel parcel = new Parcel(id, number,
                r.senderName().strip(), r.senderPhone(), r.senderCity().strip(), r.senderAddress().strip(),
                r.recipientName().strip(), r.recipientPhone(), r.recipientCity().strip(), r.recipientAddress().strip(),
                r.weight(), r.length(), r.width(), r.height(), ParcelStatus.REGISTERED, createdAt);
        return ParcelResponse.from(repository.save(parcel));
    }

    private Parcel requireParcel(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Parcel " + id + " not found"));
    }

    private void requireRegistered(Parcel parcel) {
        if (parcel.status() != ParcelStatus.REGISTERED) {
            throw new BusinessConflictException("Only REGISTERED parcels can be edited or deleted");
        }
    }
}
