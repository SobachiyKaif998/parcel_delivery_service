package com.example.parceldelivery;

import com.example.parceldelivery.dto.request.*;
import com.example.parceldelivery.entity.ParcelStatus;
import com.example.parceldelivery.exception.*;
import com.example.parceldelivery.service.*;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import reactor.test.StepVerifier;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@AutoConfigureMockMvc
class RoutePlannerTest {
    @Autowired ParcelService parcels;
    @Autowired DeliveryRouteService routes;
    @Autowired RoutePlanner planner;
    private final String city = UUID.randomUUID().toString();
    private final Duration timeout = Duration.ofSeconds(5);

    private Long parcel() {
        return parcels.create(new ParcelCreateRequest("A", "1234567", city, "1",
                "B", "7654321", "B", "2", BigDecimal.TEN, BigDecimal.ONE,
                BigDecimal.ONE, BigDecimal.ONE)).id();
    }

    private Long route(int days, int maxWeight) {
        return routes.create(new RouteCreateRequest("Route", city, "B", null,
                days, BigDecimal.valueOf(maxWeight))).id();
    }

    @Test void subscriptionSeesNewRoutesAndFiltersWeightAndActivity() {
        Long id = parcel();
        var deferred = planner.options(id, 10);
        Long slow = route(4, 20);
        Long fast = route(2, 10);
        route(1, 9);
        routes.update(route(1, 15), new RouteUpdateRequest("Off", city, "B", null, 1, BigDecimal.TEN, false));
        StepVerifier.create(deferred, 0).thenRequest(1)
                .assertNext(o -> assertEquals(fast, o.routeId())).thenRequest(1)
                .assertNext(o -> assertEquals(slow, o.routeId())).expectComplete().verify(timeout);
        StepVerifier.create(planner.fastest(id))
                .assertNext(plan -> assertEquals(fast, plan.fastest().routeId())).expectComplete().verify(timeout);
    }

    @Test void emptyPlanIsExplicit() {
        StepVerifier.create(planner.fastest(parcel()))
                .assertNext(plan -> { assertFalse(plan.available()); assertNull(plan.fastest()); })
                .expectComplete().verify(timeout);
    }

    @Test void registrationIsRequired() {
        StepVerifier.create(planner.fastest(999999999L)).expectError(ResourceNotFoundException.class).verify(timeout);
        Long id = parcel();
        parcels.updateStatus(id, ParcelStatus.REGISTERED, ParcelStatus.ACCEPTED);
        StepVerifier.create(planner.options(id, 5)).expectError(BusinessConflictException.class).verify(timeout);
    }
}
