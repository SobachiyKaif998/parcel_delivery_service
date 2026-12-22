package com.example.parceldelivery;

import com.example.parceldelivery.dto.request.*;
import com.example.parceldelivery.dto.response.ParcelResponse;
import com.example.parceldelivery.events.*;
import com.example.parceldelivery.service.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@AutoConfigureMockMvc
class DeliveryEventsTest {
    @Autowired EventStore events;
    @Autowired ObjectMapper json;
    @Autowired ParcelService parcels;
    @Autowired DeliveryRouteService routes;
    @Autowired DeliveryService deliveries;

    private ParcelResponse register() {
        return parcels.create(new ParcelCreateRequest("A", "1234567", "A", "1",
                "B", "7654321", "B", "2", BigDecimal.ONE, BigDecimal.ONE,
                BigDecimal.ONE, BigDecimal.ONE));
    }

    private Long accept(ParcelResponse p) {
        Long route = routes.create(new RouteCreateRequest("A-B", "A", "B", null, 2, BigDecimal.TEN)).id();
        return deliveries.create(new DeliveryCreateRequest(p.id(), route)).id();
    }

    private boolean receive(ParcelResponse parcel) throws Exception {
        var row = events.progress(parcel.id()).getFirst();
        return events.accept(ParcelEvent.REGISTERED, parcel.id().toString(),
                json.writeValueAsString(new ParcelEvent(1, row.eventId(), row.type(), parcel.id(),
                        null, row.occurredAt())));
    }

    @Test void registrationIsIdempotentAndAcceptanceRemovesIntake() throws Exception {
        var p = register();
        assertTrue(deliveries.intake(p.id(), 10).isEmpty());
        assertTrue(receive(p));
        assertFalse(receive(p));
        assertEquals(1, deliveries.intake(p.id(), 10).size());
        accept(p);
        assertTrue(deliveries.intake(p.id(), 10).isEmpty());
    }

    @Test void lateRegistrationDoesNotResurrectAnAcceptedParcel() throws Exception {
        var p = register();
        Long id = accept(p);
        assertTrue(receive(p));
        assertTrue(deliveries.intake(p.id(), 10).isEmpty());
        deliveries.updateStatus(id, new DeliveryStatusUpdateRequest("CANCELLED", "A", null));
        assertEquals(1, events.progress(p.id()).size());
    }

    @Test void onlyFinalTransitionCreatesDeliveredEvent() {
        var p = register();
        Long id = accept(p);
        deliveries.updateStatus(id, new DeliveryStatusUpdateRequest("IN_TRANSIT", "A", null));
        deliveries.updateStatus(id, new DeliveryStatusUpdateRequest("OUT_FOR_DELIVERY", "B", null));
        assertEquals(1, events.progress(p.id()).size());
        var result = deliveries.updateStatus(id, new DeliveryStatusUpdateRequest("DELIVERED", "B", null));
        var both = events.progress(p.id());
        assertEquals(2, both.size());
        assertEquals(ParcelEvent.DELIVERED, both.getLast().type());
        assertEquals(result.deliveredAt(), both.getLast().occurredAt());
    }
}
