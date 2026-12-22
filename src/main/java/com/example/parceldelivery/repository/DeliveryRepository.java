package com.example.parceldelivery.repository;

import com.example.parceldelivery.entity.Delivery;
import java.util.List;
import java.util.Optional;

public interface DeliveryRepository {
    Long nextId();
    Delivery save(Delivery delivery);
    Optional<Delivery> findById(Long id);
    Optional<Delivery> findByParcelId(Long parcelId);
    List<Delivery> findAll();
}

