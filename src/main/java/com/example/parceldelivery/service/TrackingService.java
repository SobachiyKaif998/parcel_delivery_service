package com.example.parceldelivery.service;

import com.example.parceldelivery.dto.response.*;
import com.example.parceldelivery.entity.TrackingRecord;
import com.example.parceldelivery.exception.ResourceNotFoundException;
import com.example.parceldelivery.repository.*;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TrackingService {
    private final ParcelService parcels;
    private final DeliveryRepository deliveries;
    private final TrackingRecordRepository tracking;

    public TrackingService(ParcelService parcels, DeliveryRepository deliveries,
            TrackingRecordRepository tracking) {
        this.parcels = parcels;
        this.deliveries = deliveries;
        this.tracking = tracking;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public TrackingResponse getByParcelId(Long id) {
        return build(parcels.getById(id));
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public TrackingResponse getByTrackingNumber(String number) {
        return build(parcels.getByTrackingNumber(number));
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public List<TrackingRecordResponse> history(Long deliveryId, Long afterId, int limit) {
        if (!deliveries.existsById(deliveryId)) {
            throw new ResourceNotFoundException("Delivery not found: " + deliveryId);
        }
        return tracking.afterId(deliveryId, afterId, PageRequest.of(0, limit))
                .stream().map(this::toResponse).toList();
    }

    private TrackingResponse build(ParcelResponse parcel) {
        return deliveries.findByParcelId(parcel.id()).map(delivery ->
                new TrackingResponse(parcel.id(), parcel.trackingNumber(), delivery.id(), parcel.status(),
                        delivery.estimatedDeliveryDate(), tracking.findByDeliveryIdOrderByIdAsc(delivery.id()).stream()
                                .map(this::toResponse).toList()))
                .orElseGet(() -> new TrackingResponse(parcel.id(), parcel.trackingNumber(), null,
                        parcel.status(), null, List.of()));
    }

    private TrackingRecordResponse toResponse(TrackingRecord r) {
        return new TrackingRecordResponse(r.id(), r.deliveryId(), r.status(),
                r.location(), r.description(), r.timestamp());
    }
}
