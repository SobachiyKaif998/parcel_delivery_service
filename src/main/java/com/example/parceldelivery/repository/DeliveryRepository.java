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
    List<Delivery> findAllByOrderByIdAsc();
}
