package com.example.parceldelivery.repository;

import com.example.parceldelivery.entity.*;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.*;

public interface DeliveryRepository extends JpaRepository<Delivery, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select x from Delivery x where x.id = :id")
    Optional<Delivery> lockById(Long id);

    Optional<Delivery> findByParcelId(Long parcelId);

    @Query("""
        select d from Delivery d
        where (:status is null or d.status = :status)
          and (:parcelId is null or d.parcel.id = :parcelId)
          and (:routeId is null or d.route.id = :routeId)
        order by d.id
        """)
    List<Delivery> search(ParcelStatus status, Long parcelId, Long routeId);
}
