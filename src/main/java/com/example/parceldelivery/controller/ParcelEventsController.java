package com.example.parceldelivery.controller;

import com.example.parceldelivery.events.EventStore;
import com.example.parceldelivery.service.ParcelService;
import jakarta.validation.constraints.Positive;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/parcels")
public class ParcelEventsController {
    private final EventStore events;
    private final ParcelService parcels;

    public ParcelEventsController(EventStore events, ParcelService parcels) {
        this.events = events;
        this.parcels = parcels;
    }

    @GetMapping("/{id}/events")
    public List<EventStore.Progress> progress(@PathVariable @Positive Long id) {
        parcels.getById(id);
        return events.progress(id);
    }
}
