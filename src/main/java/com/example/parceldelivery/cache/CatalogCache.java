package com.example.parceldelivery.cache;

import com.example.parceldelivery.dto.response.*;
import java.time.Duration;
import java.util.function.Supplier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class CatalogCache {
    public record ParcelChanged(Long id, String trackingNumber) {}
    public record RouteChanged(Long id) {}

    private final CacheAside cache;
    private final Duration parcelTtl;
    private final Duration routeTtl;

    public CatalogCache(CacheAside cache, @Value("${lab.cache.parcel}") Duration parcelTtl,
            @Value("${lab.cache.route}") Duration routeTtl) {
        this.cache = cache;
        this.parcelTtl = parcelTtl;
        this.routeTtl = routeTtl;
    }

    public ResponseEntity<ParcelResponse> parcel(Long id, Supplier<ParcelResponse> query) {
        return cache.read("pd:v1:parcel:" + id, ParcelResponse.class, parcelTtl, query);
    }

    public ResponseEntity<RouteResponse> route(Long id, Supplier<RouteResponse> query) {
        return cache.read("pd:v1:route:" + id, RouteResponse.class, routeTtl, query);
    }

    @TransactionalEventListener
    public void onParcel(ParcelChanged event) { cache.evict("pd:v1:parcel:" + event.id()); }

    @TransactionalEventListener
    public void onRoute(RouteChanged event) { cache.evict("pd:v1:route:" + event.id()); }
}
