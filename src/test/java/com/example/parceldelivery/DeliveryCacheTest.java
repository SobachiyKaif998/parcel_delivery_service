package com.example.parceldelivery;

import com.example.parceldelivery.cache.*;
import com.example.parceldelivery.dto.response.TrackingResponse;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.*;

class DeliveryCacheTest {
    private final CacheAside cache = mock(CacheAside.class);
    private final Duration trackingTtl = Duration.ofSeconds(20);
    private final DeliveryCache delivery = new DeliveryCache(cache, Duration.ofSeconds(30), trackingTtl);

    @Test void registrationHistoryAndDeliveryAreEvictedOnTheirOwnKeys() {
        delivery.invalidateAliases(new CatalogCache.ParcelChanged(12L, "PD-ABC"));
        delivery.invalidateDelivery(new DeliveryCache.StepCommitted(17L));
        verify(cache).evict("pd:v1:tracking:id:12", "pd:v1:tracking:no:PD-ABC");
        verify(cache).evict("pd:v1:delivery:17");
    }

    @Test void mixedCaseTrackingNumberUsesCanonicalKeyAndShortTtl() {
        delivery.history(" pd-aBc ", () -> { throw new AssertionError("cache is mocked"); });
        verify(cache).read(eq("pd:v1:tracking:no:PD-ABC"), eq(TrackingResponse.class), eq(trackingTtl), any());
    }
}
