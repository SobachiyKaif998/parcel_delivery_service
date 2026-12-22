package com.example.parceldelivery;

import com.example.parceldelivery.dto.request.*;
import com.example.parceldelivery.dto.response.*;
import com.example.parceldelivery.entity.ParcelStatus;
import com.example.parceldelivery.service.*;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@AutoConfigureMockMvc
class DeliveryDatabaseTest {
    @Autowired ParcelService parcels;
    @Autowired DeliveryRouteService routes;
    @Autowired DeliveryService deliveries;
    @Autowired TrackingService tracking;
    @Autowired JdbcTemplate db;

    private DeliveryResponse start() {
        var p = parcels.create(new ParcelCreateRequest("A", "1234567", "A", "1",
                "B", "7654321", "B", "2", BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE));
        var r = routes.create(new RouteCreateRequest("A-B", "A", "B", null, 2, BigDecimal.TEN));
        return deliveries.create(new DeliveryCreateRequest(p.id(), r.id()));
    }

    @Test void cursorDoesNotCrossDeliveriesOrRepeatRows() {
        var d = start();
        start();
        deliveries.updateStatus(d.id(), new DeliveryStatusUpdateRequest("IN_TRANSIT", "Hub", null));
        var first = tracking.history(d.id(), 0L, 1);
        assertEquals(1, first.size());
        var next = tracking.history(d.id(), first.getFirst().id(), 20);
        assertEquals(1, next.size());
        assertEquals(ParcelStatus.IN_TRANSIT, next.getFirst().status());
        assertEquals(d.id(), next.getFirst().deliveryId());
        assertTrue(tracking.history(d.id(), next.getFirst().id(), 20).isEmpty());
    }

    @Test void rejectedHistoryInsertRollsBackParcelAndDelivery() {
        var d = start();
        // Force a real UNIQUE violation on the last write, after both status changes.
        db.update("""
                insert into tracking_records(delivery_id, status, location, occurred_at)
                values (?, 'IN_TRANSIT', 'conflict', current_timestamp)
                """, d.id());
        try {
            assertThrows(DataIntegrityViolationException.class, () -> deliveries.updateStatus(d.id(),
                    new DeliveryStatusUpdateRequest("IN_TRANSIT", "Hub", null)));
            assertEquals(ParcelStatus.ACCEPTED, parcels.getById(d.parcelId()).status());
            assertEquals(d, deliveries.getById(d.id()));
            assertEquals(2, tracking.history(d.id(), 0L, 10).size());
        } finally {
            db.update("delete from tracking_records where delivery_id=? and status='IN_TRANSIT'", d.id());
        }
    }

    @Test void foreignKeyRejectsOrphanStep() {
        assertThrows(DataIntegrityViolationException.class, () -> db.update("""
                insert into tracking_records(delivery_id, status, location, occurred_at)
                values (-1, 'ACCEPTED', 'Hub', current_timestamp)
                """));
    }
}
