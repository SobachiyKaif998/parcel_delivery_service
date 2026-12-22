package com.example.parceldelivery.repository;

import com.example.parceldelivery.entity.*;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;

public interface DeliveryRouteRepository extends JpaRepository<DeliveryRoute, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select x from DeliveryRoute x where x.id = :id")
    Optional<DeliveryRoute> lockById(Long id);

    @Query("""
        select r from DeliveryRoute r
        where r.active = true and lower(r.originCity) = :origin
          and lower(r.destinationCity) = :destination and r.maxWeight >= :weight
        order by r.estimatedDays, r.id
        """)
    List<DeliveryRoute> suitable(String origin, String destination, BigDecimal weight,
                                 Pageable page);

    @Query("""
        select r from DeliveryRoute r
        where (:origin is null or lower(r.originCity) = :origin)
          and (:destination is null or lower(r.destinationCity) = :destination)
          and (:active is null or r.active = :active)
        order by r.id
        """)
    List<DeliveryRoute> search(String origin, String destination, Boolean active);
}
