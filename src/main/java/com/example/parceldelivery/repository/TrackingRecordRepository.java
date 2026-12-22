package com.example.parceldelivery.repository;

import com.example.parceldelivery.entity.*;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;

public interface TrackingRecordRepository extends JpaRepository<TrackingRecord, Long> {
    List<TrackingRecord> findByDeliveryIdOrderByIdAsc(Long deliveryId);

    @Query("""
        select t from TrackingRecord t where t.delivery.id = :deliveryId and t.id > :after
        order by t.id
        """)
    List<TrackingRecord> afterId(Long deliveryId, Long after, Pageable page);
}
