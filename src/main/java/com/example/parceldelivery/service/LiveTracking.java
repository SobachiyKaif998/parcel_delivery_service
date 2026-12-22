package com.example.parceldelivery.service;

import com.example.parceldelivery.dto.response.*;
import com.example.parceldelivery.entity.ParcelStatus;
import java.time.*;
import java.util.Arrays;
import java.util.List;
import org.springframework.stereotype.Service;
import reactor.core.publisher.*;

@Service
public class LiveTracking {
    public record Summary(Long parcelId, Long deliveryId, ParcelStatus status, String location,
                          Instant lastUpdate, LocalDate estimatedDeliveryDate, int steps, List<ParcelStatus> next) {}

    private final TrackingService tracking;

    public LiveTracking(TrackingService tracking) { this.tracking = tracking; }

    private Mono<TrackingResponse> current(Long parcelId) {
        return DbReads.run(() -> tracking.getByParcelId(parcelId));
    }

    public Mono<Summary> summary(Long parcelId) {
        return current(parcelId).map(t -> {
            var last = t.history().isEmpty() ? null : t.history().getLast();
            var allowed = Arrays.stream(ParcelStatus.values()).filter(t.status()::canTransitionTo).toList();
            return new Summary(t.parcelId(), t.deliveryId(), t.status(), last == null ? null : last.location(),
                    last == null ? null : last.timestamp(), t.estimatedDeliveryDate(), t.history().size(), allowed);
        });
    }

    // Repeat only after the previous consistent snapshot completed. Each history has at most four steps.
    public Flux<TrackingRecordResponse> watch(Long parcelId, long afterId, Duration duration) {
        return current(parcelId)
                .repeatWhen(completed -> completed.delayElements(Duration.ofSeconds(1)))
                .takeUntil(t -> t.status() == ParcelStatus.DELIVERED || t.status() == ParcelStatus.CANCELLED)
                .concatMapIterable(TrackingResponse::history)
                .filter(row -> row.id() > afterId)
                .distinct(TrackingRecordResponse::id)
                .take(duration);
    }
}
