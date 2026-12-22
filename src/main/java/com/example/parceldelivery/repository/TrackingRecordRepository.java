package com.example.parceldelivery.repository;

import com.example.parceldelivery.entity.TrackingRecord;
import java.util.List;

public interface TrackingRecordRepository {
    Long nextId();
    TrackingRecord save(TrackingRecord record);
    List<TrackingRecord> findByDeliveryId(Long deliveryId);
}

