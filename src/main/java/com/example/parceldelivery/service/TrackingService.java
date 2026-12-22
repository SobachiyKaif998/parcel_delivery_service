package com.example.parceldelivery.service;

import com.example.parceldelivery.config.BusinessOperationLock;
import com.example.parceldelivery.dto.response.*;
import com.example.parceldelivery.entity.TrackingRecord;
import com.example.parceldelivery.repository.*;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class TrackingService {
    private final ParcelService parcels;
    private final DeliveryRepository deliveries;
    private final TrackingRecordRepository tracking;
    private final BusinessOperationLock lock;

    public TrackingService(ParcelService parcels, DeliveryRepository deliveries,
            TrackingRecordRepository tracking, BusinessOperationLock lock) {
        this.parcels = parcels;
        this.deliveries = deliveries;
        this.tracking = tracking;
        this.lock = lock;
    }

    public TrackingResponse getByParcelId(Long id) {
        return lock.execute(() -> build(parcels.getById(id)));
    }

    public TrackingResponse getByTrackingNumber(String number) {
        return lock.execute(() -> build(parcels.getByTrackingNumber(number)));
    }

    private TrackingResponse build(ParcelResponse parcel) {
        return deliveries.findByParcelId(parcel.id()).map(delivery ->
                new TrackingResponse(parcel.id(), parcel.trackingNumber(), delivery.id(), parcel.status(),
                        delivery.estimatedDeliveryDate(), tracking.findByDeliveryId(delivery.id()).stream()
                                .map(this::toResponse).toList()))
                .orElseGet(() -> new TrackingResponse(parcel.id(), parcel.trackingNumber(), null,
                        parcel.status(), null, List.of()));
    }

    private TrackingRecordResponse toResponse(TrackingRecord r) {
        return new TrackingRecordResponse(r.id(), r.deliveryId(), r.status(),
                r.location(), r.description(), r.timestamp());
    }
}

