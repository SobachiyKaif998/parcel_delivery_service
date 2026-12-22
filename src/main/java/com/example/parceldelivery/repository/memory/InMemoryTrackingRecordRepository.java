package com.example.parceldelivery.repository.memory;

import com.example.parceldelivery.entity.TrackingRecord;
import com.example.parceldelivery.repository.TrackingRecordRepository;
import org.springframework.stereotype.Repository;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Repository
public class InMemoryTrackingRecordRepository implements TrackingRecordRepository {
    private final Map<Long, TrackingRecord> storage = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong();

    @Override public Long nextId() { return sequence.incrementAndGet(); }

    @Override public TrackingRecord save(TrackingRecord record) {
        storage.put(record.id(), record);
        return record;
    }

    @Override public List<TrackingRecord> findByDeliveryId(Long deliveryId) {
        // IDs are generated under the common lock and preserve event order.
        return storage.values().stream().filter(r -> r.deliveryId().equals(deliveryId))
                .sorted(Comparator.comparing(TrackingRecord::id)).toList();
    }
}

