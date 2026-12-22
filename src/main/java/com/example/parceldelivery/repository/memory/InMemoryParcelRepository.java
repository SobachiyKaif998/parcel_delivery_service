package com.example.parceldelivery.repository.memory;

import com.example.parceldelivery.entity.Parcel;
import com.example.parceldelivery.repository.ParcelRepository;
import org.springframework.stereotype.Repository;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Repository
public class InMemoryParcelRepository implements ParcelRepository {
    private final Map<Long, Parcel> storage = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong();

    @Override
    public Long nextId() {
        return sequence.incrementAndGet();
    }

    @Override
    public Parcel save(Parcel value) {
        storage.put(value.id(), value);
        return value;
    }

    @Override
    public Optional<Parcel> findById(Long id) {
        return Optional.ofNullable(storage.get(id));
    }

    @Override
    public List<Parcel> findAll() {
        return storage.values().stream().sorted(Comparator.comparing(Parcel::id)).toList();
    }

    @Override
    public Optional<Parcel> findByTrackingNumber(String trackingNumber) {
        return storage.values().stream()
                .filter(p -> p.trackingNumber().equalsIgnoreCase(trackingNumber))
                .findFirst();
    }

    @Override
    public void deleteById(Long id) {
        storage.remove(id);
    }
}
