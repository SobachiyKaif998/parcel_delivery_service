package com.example.parceldelivery.controller;

import com.example.parceldelivery.dto.response.TrackingRecordResponse;
import com.example.parceldelivery.service.LiveTracking;
import jakarta.validation.constraints.*;
import java.time.Duration;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.*;

@RestController
@RequestMapping("/api/reactive/parcels/{id}/tracking")
public class LiveTrackingController {
    private final LiveTracking tracking;

    public LiveTrackingController(LiveTracking tracking) { this.tracking = tracking; }

    @GetMapping
    public Mono<LiveTracking.Summary> summary(@PathVariable @Positive Long id) {
        return tracking.summary(id);
    }

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<TrackingRecordResponse>> stream(@PathVariable @Positive Long id,
            @RequestParam(defaultValue = "0") @PositiveOrZero long afterId,
            @RequestHeader(name = "Last-Event-ID", defaultValue = "0") @PositiveOrZero long last,
            @RequestParam(defaultValue = "30") @Min(1) @Max(60) int seconds) {
        return tracking.watch(id, Math.max(last, afterId), Duration.ofSeconds(seconds))
                .map(row -> ServerSentEvent.builder(row).id(row.id().toString()).event("status").build());
    }
}
