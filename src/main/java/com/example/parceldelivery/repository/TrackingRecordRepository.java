package com.example.parceldelivery.repository;

import com.example.parceldelivery.entity.*;
import java.util.List;
import org.springframework.data.jpa.repository.*;

public interface TrackingRecordRepository extends JpaRepository<TrackingRecord, Long> {
    List<TrackingRecord> findByDeliveryIdOrderByIdAsc(Long deliveryId);
}
