package com.example.parceldelivery.repository.memory;

import com.example.parceldelivery.entity.Delivery;
import com.example.parceldelivery.repository.DeliveryRepository;
import org.springframework.stereotype.Repository;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Repository
public class InMemoryDeliveryRepository implements DeliveryRepository {
    private final Map<Long, Delivery> storage = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong();

    @Override public Long nextId() { return sequence.incrementAndGet(); }

    @Override public Delivery save(Delivery delivery) {
        storage.put(delivery.id(), delivery);
        return delivery;
    }

    @Override public Optional<Delivery> findById(Long id) {
        return Optional.ofNullable(storage.get(id));
    }

    @Override public Optional<Delivery> findByParcelId(Long parcelId) {
        return storage.values().stream().filter(d -> d.parcelId().equals(parcelId)).findFirst();
    }

    @Override public List<Delivery> findAll() {
        return storage.values().stream().sorted(Comparator.comparing(Delivery::id)).toList();
    }
}

