package com.example.parceldelivery.repository;

import com.example.parceldelivery.entity.Parcel;

import java.util.List;
import java.util.Optional;

public interface ParcelRepository {
    Long nextId();
    Parcel save(Parcel value);
    Optional<Parcel> findById(Long id);
    List<Parcel> findAll();
    Optional<Parcel> findByTrackingNumber(String trackingNumber);
    void deleteById(Long id);
}
