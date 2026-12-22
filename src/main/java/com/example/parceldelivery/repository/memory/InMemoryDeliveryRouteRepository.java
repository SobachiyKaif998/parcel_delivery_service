package com.example.parceldelivery.repository.memory;

import com.example.parceldelivery.entity.DeliveryRoute;
import com.example.parceldelivery.repository.DeliveryRouteRepository;
import org.springframework.stereotype.Repository;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Repository
public class InMemoryDeliveryRouteRepository implements DeliveryRouteRepository {
    private final Map<Long, DeliveryRoute> storage = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong();

    @Override
    public Long nextId() {
        return sequence.incrementAndGet();
    }

    @Override
    public DeliveryRoute save(DeliveryRoute value) {
        storage.put(value.id(), value);
        return value;
    }

    @Override
    public Optional<DeliveryRoute> findById(Long id) {
        return Optional.ofNullable(storage.get(id));
    }

    @Override
    public List<DeliveryRoute> findAll() {
        return storage.values().stream().sorted(Comparator.comparing(DeliveryRoute::id)).toList();
    }
}
