package com.example.parceldelivery;

import com.example.parceldelivery.cache.CacheAside;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CacheAsideTest {
    private final StringRedisTemplate redis = mock(StringRedisTemplate.class);
    private final CacheAside cache = new CacheAside(redis, new ObjectMapper(), true);
    private final Duration ttl = Duration.ofSeconds(60);
    private ValueOperations<String,String> values;

    @BeforeEach @SuppressWarnings("unchecked")
    void setup() {
        values = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(values);
    }

    @Test void hitDoesNotCallDatabase() {
        when(values.get("route")).thenReturn("42");
        var result = cache.read("route", Integer.class, ttl, () -> fail("unexpected database call"));
        assertEquals(42, result.getBody());
        assertEquals("HIT", result.getHeaders().getFirst("X-Cache"));
    }

    @Test void disconnectedRedisLoadsExactlyOnce() {
        when(values.get("route")).thenThrow(new IllegalStateException("offline"));
        var calls = new AtomicInteger();
        var result = cache.read("route", Integer.class, ttl, calls::incrementAndGet);
        assertEquals("BYPASS", result.getHeaders().getFirst("X-Cache"));
        assertEquals(1, calls.get());
    }

    @Test void missingResourceIsNotCached() {
        when(values.setIfAbsent(eq("parcel"), anyString(), any(Duration.class))).thenReturn(true);
        assertThrows(IllegalArgumentException.class, () -> cache.read("parcel", String.class, ttl,
                () -> { throw new IllegalArgumentException("missing"); }));
        verify(redis).delete(List.of("parcel"));
    }
}
