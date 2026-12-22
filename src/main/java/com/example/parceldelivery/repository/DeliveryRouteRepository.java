package com.example.parceldelivery.repository;

import com.example.parceldelivery.entity.DeliveryRoute;

import java.util.List;
import java.util.Optional;

public interface DeliveryRouteRepository {
    Long nextId();
    DeliveryRoute save(DeliveryRoute value);
    Optional<DeliveryRoute> findById(Long id);
    List<DeliveryRoute> findAll();
}
