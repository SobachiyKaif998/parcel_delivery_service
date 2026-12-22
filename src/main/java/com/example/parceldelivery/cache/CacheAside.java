package com.example.parceldelivery.cache;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import org.slf4j.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

@Component
public class CacheAside {
    private static final Logger log = LoggerFactory.getLogger(CacheAside.class);
    // DEL after a write also cancels a stale read already in flight.
    private static final DefaultRedisScript<Long> FILL = new DefaultRedisScript<>("""
            if redis.call('GET',KEYS[1]) == ARGV[1] then
                redis.call('SET',KEYS[1],ARGV[2],'PX',ARGV[3])
                return 1
            end
            return 0
            """, Long.class);
    private final StringRedisTemplate redis;
    private final ObjectMapper json;
    private final boolean enabled;

    public CacheAside(StringRedisTemplate redis, ObjectMapper json, @Value("${lab.cache.enabled}") boolean enabled) {
        this.redis = redis;
        this.json = json;
        this.enabled = enabled;
    }

    public <T> ResponseEntity<T> read(String key, Class<T> type, Duration ttl, Supplier<T> query) {
        if (!enabled) return result("BYPASS", query.get());
        String token = "loading:" + UUID.randomUUID();
        boolean owner;
        try {
            String raw = redis.opsForValue().get(key);
            if (raw != null && !raw.startsWith("loading:")) {
                return result("HIT", json.readValue(raw, type));
            }
            owner = Boolean.TRUE.equals(redis.opsForValue().setIfAbsent(key, token, Duration.ofSeconds(5)));
        } catch (JsonProcessingException e) {
            evict(key);
            return result("BYPASS", query.get());
        } catch (RuntimeException e) {
            log.warn("Redis read unavailable: {}", e.getMessage());
            return result("BYPASS", query.get());
        }

        // Database errors propagate to the original REST exception handler. No negative caching.
        T value;
        try {
            value = query.get();
        } catch (RuntimeException e) {
            if (owner) evict(key);
            throw e;
        }
        if (owner) {
            try {
                redis.execute(FILL, List.of(key), token, json.writeValueAsString(value),
                        Long.toString(ttl.toMillis()));
            } catch (RuntimeException | JsonProcessingException e) {
                log.warn("Redis fill unavailable: {}", e.getMessage());
                return result("BYPASS", value);
            }
        }
        return result("MISS", value);
    }

    public void evict(String... keys) {
        if (!enabled) return;
        try {
            redis.delete(List.of(keys));
        } catch (RuntimeException e) {
            log.warn("Redis invalidation failed. Remaining TTL bounds staleness: {}", e.getMessage());
        }
    }

    private <T> ResponseEntity<T> result(String source, T value) {
        return ResponseEntity.ok().header("X-Cache", source).body(value);
    }
}
