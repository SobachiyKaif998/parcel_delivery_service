package com.example.parceldelivery.repository;

import com.example.parceldelivery.entity.*;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.*;

public interface DeliveryRouteRepository extends JpaRepository<DeliveryRoute, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select x from DeliveryRoute x where x.id = :id")
    Optional<DeliveryRoute> lockById(Long id);

    @Query("""
        select r from DeliveryRoute r
        where (:origin is null or lower(r.originCity) = :origin)
          and (:destination is null or lower(r.destinationCity) = :destination)
          and (:active is null or r.active = :active)
        order by r.id
        """)
    List<DeliveryRoute> search(String origin, String destination, Boolean active);
}
