package com.example.parceldelivery;

import com.example.parceldelivery.config.BusinessOperationLock;
import com.example.parceldelivery.dto.request.*;
import com.example.parceldelivery.dto.response.*;
import com.example.parceldelivery.entity.ParcelStatus;
import com.example.parceldelivery.exception.*;
import com.example.parceldelivery.repository.memory.*;
import com.example.parceldelivery.service.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.ZoneOffset;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;

class DeliveryModuleTest {
    private ParcelService parcels;
    private DeliveryRouteService routes;
    private DeliveryService deliveries;
    private TrackingService tracking;

    @BeforeEach
    void setup() {
        var lock = new BusinessOperationLock();
        parcels = new ParcelService(new InMemoryParcelRepository(), lock);
        routes = new DeliveryRouteService(new InMemoryDeliveryRouteRepository(), lock);
        var repo = new InMemoryDeliveryRepository();
        var records = new InMemoryTrackingRecordRepository();
        deliveries = new DeliveryService(repo, records, parcels, routes, lock);
        tracking = new TrackingService(parcels, repo, records, lock);
    }

    private BigDecimal d(String n) { return new BigDecimal(n); }
    private ParcelResponse parcel(String weight) {
        return parcels.create(new ParcelCreateRequest("Ivan", "+79990000001", "Moscow", "Address 1",
                "Anna", "+79990000002", "Kazan", "Address 2", d(weight), d("30"), d("20"), d("15")));
    }
    private RouteResponse route(String destination, String maxWeight) {
        return routes.create(new RouteCreateRequest("Route", "moscow", destination, null, 3, d(maxWeight)));
    }
    private DeliveryResponse create(ParcelResponse p, RouteResponse r) {
        return deliveries.create(new DeliveryCreateRequest(p.id(), r.id()));
    }
    private DeliveryResponse step(Long id, String status, String city) {
        return deliveries.updateStatus(id, new DeliveryStatusUpdateRequest(status, city, null));
    }
    private void deactivate(RouteResponse r) {
        routes.update(r.id(), new RouteUpdateRequest(r.name(), r.originCity(), r.destinationCity(), null,
                8, r.maxWeight(), false));
    }
    private void unchanged(ParcelResponse p) {
        assertEquals(ParcelStatus.REGISTERED, parcels.getById(p.id()).status());
        assertTrue(deliveries.getAll(null, p.id(), null).isEmpty());
        assertTrue(tracking.getByParcelId(p.id()).history().isEmpty());
    }

    @Test
    void trackingBeforeDeliveryAndUnknownParcel() {
        var p = parcel("3.5");
        var t = tracking.getByTrackingNumber(p.trackingNumber().toLowerCase(java.util.Locale.ROOT));
        assertEquals(ParcelStatus.REGISTERED, t.status());
        assertNull(t.deliveryId());
        assertNull(t.estimatedDeliveryDate());
        assertTrue(t.history().isEmpty());
        assertThrows(ResourceNotFoundException.class, () -> tracking.getByParcelId(999L));
        assertThrows(ResourceNotFoundException.class, () -> tracking.getByTrackingNumber("UNKNOWN"));
    }

    @Test
    void createUpdatesParcelAndStartsHistoryWithCalculatedDate() {
        var p = parcel("20.000");
        var r = route("kazan", "20");
        var result = create(p, r);
        assertEquals(ParcelStatus.ACCEPTED, result.status());
        assertEquals(ParcelStatus.ACCEPTED, parcels.getById(p.id()).status());
        assertEquals(LocalDate.ofInstant(result.createdAt(), ZoneOffset.UTC).plusDays(3), result.estimatedDeliveryDate());
        assertNull(result.dispatchedAt());
        assertNull(result.deliveredAt());
        var t = tracking.getByParcelId(p.id());
        assertEquals(result.id(), t.deliveryId());
        assertEquals(1, t.history().size());
        assertEquals("Moscow", t.history().getFirst().location());
        assertEquals(result.createdAt(), t.history().getFirst().timestamp());
        assertEquals(List.of(result), deliveries.getAll(ParcelStatus.ACCEPTED, p.id(), r.id()));
    }

    @Test
    void rejectsUnknownParcelOrRoute() {
        var p = parcel("1");
        var r = route("Kazan", "20");
        assertThrows(ResourceNotFoundException.class, () -> deliveries.create(new DeliveryCreateRequest(999L, r.id())));
        assertThrows(ResourceNotFoundException.class, () -> deliveries.create(new DeliveryCreateRequest(p.id(), 999L)));
        unchanged(p);
    }

    @Test
    void rejectsInactiveWrongDirectionAndExcessiveWeightWithoutWrites() {
        var p = parcel("21");
        var wrong = route("Tver", "50");
        var light = route("Kazan", "20");
        var inactive = route("Kazan", "50");
        deactivate(inactive);
        assertThrows(BusinessConflictException.class, () -> create(p, wrong));
        unchanged(p);
        assertThrows(BusinessConflictException.class, () -> create(p, light));
        unchanged(p);
        assertThrows(BusinessConflictException.class, () -> create(p, inactive));
        unchanged(p);
    }

    @Test
    void duplicateDeliveryAndParcelDeletionAreRejected() {
        var p = parcel("2");
        var r = route("Kazan", "20");
        create(p, r);
        assertThrows(BusinessConflictException.class, () -> create(p, r));
        assertThrows(BusinessConflictException.class, () -> parcels.delete(p.id()));
        assertEquals(1, deliveries.getAll(null, p.id(), null).size());
        assertEquals(1, tracking.getByParcelId(p.id()).history().size());
    }

    @Test
    void completeLifecycleSynchronizesStatusesTimestampsAndHistory() {
        var p = parcel("2");
        var r = route("Kazan", "20");
        var delivery = create(p, r);
        var sent = step(delivery.id(), "IN_TRANSIT", "Moscow");
        assertNotNull(sent.dispatchedAt());
        assertNull(sent.deliveredAt());
        step(delivery.id(), "OUT_FOR_DELIVERY", "Kazan");
        var result = step(delivery.id(), "DELIVERED", "Kazan");
        assertEquals(sent.dispatchedAt(), result.dispatchedAt());
        assertNotNull(result.deliveredAt());
        assertEquals(delivery.estimatedDeliveryDate(), result.estimatedDeliveryDate());
        assertEquals(ParcelStatus.DELIVERED, parcels.getById(p.id()).status());
        var t = tracking.getByTrackingNumber(p.trackingNumber());
        assertEquals(t, tracking.getByParcelId(p.id()));
        assertEquals(List.of(ParcelStatus.ACCEPTED, ParcelStatus.IN_TRANSIT, ParcelStatus.OUT_FOR_DELIVERY,
                ParcelStatus.DELIVERED), t.history().stream().map(TrackingRecordResponse::status).toList());
        assertEquals(sent.dispatchedAt(), t.history().get(1).timestamp());
        assertEquals(result.deliveredAt(), t.history().getLast().timestamp());
        assertThrows(BusinessConflictException.class, () -> step(delivery.id(), "CANCELLED", "Kazan"));
        assertEquals(4, tracking.getByParcelId(p.id()).history().size());
    }

    @Test
    void skippingRepeatingAndInvalidInputDoNotAppendHistory() {
        var p = parcel("1");
        var delivery = create(p, route("Kazan", "20"));
        assertThrows(BusinessConflictException.class, () -> step(delivery.id(), "DELIVERED", "Kazan"));
        assertThrows(BusinessConflictException.class, () -> step(delivery.id(), "ACCEPTED", "Moscow"));
        assertThrows(InvalidRequestException.class, () -> step(delivery.id(), "IN_TRANSIT", " "));
        assertThrows(InvalidRequestException.class, () -> step(delivery.id(), "UNKNOWN", "Moscow"));
        assertEquals(delivery, deliveries.getById(delivery.id()));
        assertEquals(ParcelStatus.ACCEPTED, parcels.getById(p.id()).status());
        assertEquals(1, tracking.getByParcelId(p.id()).history().size());
    }

    @Test
    void cancellationIsTerminalAndForbiddenAfterDispatch() {
        var p = parcel("1");
        var r = route("Kazan", "20");
        var delivery = create(p, r);
        var cancelled = step(delivery.id(), "CANCELLED", "Moscow");
        assertNull(cancelled.dispatchedAt());
        assertNull(cancelled.deliveredAt());
        assertEquals(ParcelStatus.CANCELLED, parcels.getById(p.id()).status());
        assertEquals(2, tracking.getByParcelId(p.id()).history().size());
        assertThrows(BusinessConflictException.class, () -> create(p, r));
        assertThrows(BusinessConflictException.class, () -> step(delivery.id(), "IN_TRANSIT", "Moscow"));
        var second = create(parcel("2"), r);
        step(second.id(), "IN_TRANSIT", "Moscow");
        assertThrows(BusinessConflictException.class, () -> step(second.id(), "CANCELLED", "Moscow"));
    }

    @Test
    void routeDeactivationDoesNotInterruptExistingDeliveryOrChangeDate() {
        var r = route("Kazan", "20");
        var delivery = create(parcel("1"), r);
        deactivate(r);
        assertEquals(delivery.estimatedDeliveryDate(), step(delivery.id(), "IN_TRANSIT", "Moscow").estimatedDeliveryDate());
        assertThrows(BusinessConflictException.class, () -> create(parcel("1"), r));
    }

    @Test
    void concurrentRequestsCreateExactlyOneDelivery() throws Exception {
        var p = parcel("1");
        var r = route("Kazan", "20");
        var start = new CountDownLatch(1);
        Callable<Boolean> attempt = () -> {
            start.await();
            try { create(p, r); return true; }
            catch (BusinessConflictException ex) { return false; }
        };
        try (var executor = Executors.newFixedThreadPool(2)) {
            var a = executor.submit(attempt);
            var b = executor.submit(attempt);
            start.countDown();
            assertNotEquals(a.get(5, TimeUnit.SECONDS), b.get(5, TimeUnit.SECONDS));
        }
        assertEquals(1, deliveries.getAll(null, p.id(), null).size());
        assertEquals(1, tracking.getByParcelId(p.id()).history().size());
        assertEquals(ParcelStatus.ACCEPTED, parcels.getById(p.id()).status());
    }
}

