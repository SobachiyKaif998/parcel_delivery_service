package com.example.parceldelivery.cache;

import com.example.parceldelivery.dto.response.*;
import java.time.Duration;
import java.util.Locale;
import java.util.function.Supplier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class DeliveryCache {
    public record StepCommitted(Long deliveryId) {}

    private final CacheAside cache;
    private final Duration deliveryTtl;
    private final Duration trackingTtl;

    public DeliveryCache(CacheAside cache, @Value("${lab.cache.delivery}") Duration deliveryTtl,
            @Value("${lab.cache.tracking}") Duration trackingTtl) {
        this.cache = cache;
        this.deliveryTtl = deliveryTtl;
        this.trackingTtl = trackingTtl;
    }

    public ResponseEntity<DeliveryResponse> delivery(Long id, Supplier<DeliveryResponse> query) {
        return cache.read("pd:v1:delivery:" + id, DeliveryResponse.class, deliveryTtl, query);
    }

    public ResponseEntity<TrackingResponse> history(Long id, Supplier<TrackingResponse> query) {
        return cache.read("pd:v1:tracking:id:" + id, TrackingResponse.class, trackingTtl, query);
    }

    public ResponseEntity<TrackingResponse> history(String number, Supplier<TrackingResponse> query) {
        return cache.read(numberKey(number), TrackingResponse.class, trackingTtl, query);
    }

    // Also covers the empty REGISTERED history and deletion before acceptance.
    @TransactionalEventListener
    public void invalidateAliases(CatalogCache.ParcelChanged event) {
        cache.evict("pd:v1:tracking:id:" + event.id(), numberKey(event.trackingNumber()));
    }

    @TransactionalEventListener
    public void invalidateDelivery(StepCommitted event) {
        cache.evict("pd:v1:delivery:" + event.deliveryId());
    }

    private String numberKey(String number) {
        return "pd:v1:tracking:no:" + number.strip().toUpperCase(Locale.ROOT);
    }
}
