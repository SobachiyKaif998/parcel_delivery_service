package com.example.parceldelivery;

import com.example.parceldelivery.dto.request.*;
import com.example.parceldelivery.entity.ParcelStatus;
import com.example.parceldelivery.exception.ResourceNotFoundException;
import com.example.parceldelivery.service.*;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import reactor.test.StepVerifier;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@AutoConfigureMockMvc
class LiveTrackingTest {
    @Autowired ParcelService parcels;
    @Autowired DeliveryRouteService routes;
    @Autowired DeliveryService deliveries;
    @Autowired TrackingService tracking;
    @Autowired LiveTracking live;
    private final Duration timeout = Duration.ofSeconds(6);

    private Long parcel() {
        return parcels.create(new ParcelCreateRequest("A", "1234567", "A", "1",
                "B", "7654321", "B", "2", BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE)).id();
    }

    private Long start(Long id) {
        Long route = routes.create(new RouteCreateRequest("A-B", "A", "B", null, 2, BigDecimal.TEN)).id();
        return deliveries.create(new DeliveryCreateRequest(id, route)).id();
    }

    @Test void registrationSummaryHasNoInventedEvent() {
        StepVerifier.create(live.summary(parcel())).assertNext(view -> {
            assertEquals(0, view.steps());
            assertNull(view.location());
            assertEquals(List.of(ParcelStatus.ACCEPTED), view.next());
        }).expectComplete().verify(timeout);
    }

    @Test void liveSubscriberSeesNewCommitOnceAndFinishesOnCancellation() {
        Long p = parcel();
        Long d = start(p);
        StepVerifier.create(live.watch(p, 0, Duration.ofSeconds(20)))
                .assertNext(t -> assertEquals(ParcelStatus.ACCEPTED, t.status()))
                .then(() -> deliveries.updateStatus(d, new DeliveryStatusUpdateRequest("CANCELLED", "A", null)))
                .assertNext(t -> assertEquals(ParcelStatus.CANCELLED, t.status()))
                .expectComplete().verify(timeout);
    }

    @Test void resumeSkipsOldStepsAndFinalStreamClosesWithoutWaiting() {
        Long p = parcel();
        Long d = start(p);
        long first = tracking.getByParcelId(p).history().getFirst().id();
        for (String step : List.of("IN_TRANSIT", "OUT_FOR_DELIVERY", "DELIVERED")) {
            deliveries.updateStatus(d, new DeliveryStatusUpdateRequest(step, "Hub", null));
        }
        StepVerifier.create(live.watch(p, first, Duration.ofSeconds(20)).map(t -> t.status()))
                .expectNext(ParcelStatus.IN_TRANSIT, ParcelStatus.OUT_FOR_DELIVERY, ParcelStatus.DELIVERED)
                .expectComplete().verify(timeout);
    }

    @Test void missingParcelPropagatesError() {
        StepVerifier.create(live.summary(999999999L)).expectError(ResourceNotFoundException.class).verify(timeout);
    }
}
