package com.example.parceldelivery.repository;

import com.example.parceldelivery.entity.*;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.*;

public interface ParcelRepository extends JpaRepository<Parcel, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select x from Parcel x where x.id = :id")
    Optional<Parcel> lockById(Long id);

    Optional<Parcel> findByTrackingNumber(String number);

    @Query("""
        select p from Parcel p
        where (:status is null or p.status = :status)
          and (:sender is null or lower(p.senderCity) = :sender)
          and (:recipient is null or lower(p.recipientCity) = :recipient)
        order by p.id
        """)
    List<Parcel> search(ParcelStatus status, String sender, String recipient);
}
