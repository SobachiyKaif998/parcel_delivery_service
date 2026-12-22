package com.example.parceldelivery;

import com.example.parceldelivery.config.BusinessOperationLock;
import com.example.parceldelivery.dto.request.ParcelCreateRequest;
import com.example.parceldelivery.dto.request.ParcelUpdateRequest;
import com.example.parceldelivery.dto.request.RouteCreateRequest;
import com.example.parceldelivery.dto.request.RouteUpdateRequest;
import com.example.parceldelivery.exception.BusinessConflictException;
import com.example.parceldelivery.exception.ResourceNotFoundException;
import com.example.parceldelivery.repository.memory.InMemoryDeliveryRouteRepository;
import com.example.parceldelivery.repository.memory.InMemoryParcelRepository;
import com.example.parceldelivery.service.DeliveryRouteService;
import com.example.parceldelivery.service.ParcelService;
import org.junit.jupiter.api.Test;

import static com.example.parceldelivery.entity.ParcelStatus.*;
import static java.math.BigDecimal.ONE;
import static java.math.BigDecimal.TEN;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ParcelModuleTest {
    private final BusinessOperationLock lock = new BusinessOperationLock();
    private final ParcelService parcels = new ParcelService(new InMemoryParcelRepository(), lock);
    private final DeliveryRouteService routes = new DeliveryRouteService(new InMemoryDeliveryRouteRepository(), lock);
    private final ParcelCreateRequest parcel = new ParcelCreateRequest(
            "Иван", "+79990000001", "Москва", "Адрес 1",
            "Анна", "+79990000002", "Казань", "Адрес 2", ONE, TEN, TEN, TEN);
    private final ParcelUpdateRequest change = new ParcelUpdateRequest(
            "Иван", "+79990000001", "Москва", "Адрес 1",
            "Анна", "+79990000002", "Казань", "Адрес 2", TEN, TEN, TEN, TEN);
    private final RouteCreateRequest route = new RouteCreateRequest("Экспресс", "Москва", "Казань", "", 2, TEN);

    @Test
    void createsDistinctTrackingNumbersAndLooksUpParcel() {
        var first = parcels.create(parcel);
        var second = parcels.create(parcel);
        assertThat(first.trackingNumber()).isNotBlank().isNotEqualTo(second.trackingNumber());
        assertThat(parcels.getByTrackingNumber(first.trackingNumber())).isEqualTo(first);
        assertThat(parcels.getAll(REGISTERED, "москва", "Казань")).containsExactly(first, second);
        assertThat(parcels.getAll(ACCEPTED, null, null)).isEmpty();
    }

    @Test
    void editPreservesServerFieldsAndDeleteRemovesTrackingNumber() {
        var created = parcels.create(parcel);
        var edited = parcels.update(created.id(), change);
        assertThat(edited.weight()).isEqualTo(TEN);
        assertThat(edited.trackingNumber()).isEqualTo(created.trackingNumber());
        assertThat(edited.createdAt()).isEqualTo(created.createdAt());
        parcels.delete(created.id());
        assertThrows(ResourceNotFoundException.class, () -> parcels.getByTrackingNumber(created.trackingNumber()));
    }

    @Test
    void acceptedParcelCannotBeEditedOrDeleted() {
        Long id = parcels.create(parcel).id();
        lock.execute(() -> parcels.updateStatus(id, REGISTERED, ACCEPTED));
        assertThrows(BusinessConflictException.class, () -> parcels.update(id, change));
        assertThrows(BusinessConflictException.class, () -> parcels.delete(id));
        assertThat(parcels.getById(id).weight()).isEqualTo(ONE);
    }

    @Test
    void followsDeliveryChainAndRejectsSkippedOrStaleTransitions() {
        Long id = parcels.create(parcel).id();
        assertThrows(BusinessConflictException.class, () -> parcels.updateStatus(id, REGISTERED, DELIVERED));
        parcels.updateStatus(id, REGISTERED, ACCEPTED);
        assertThrows(BusinessConflictException.class, () -> parcels.updateStatus(id, REGISTERED, IN_TRANSIT));
        parcels.updateStatus(id, ACCEPTED, IN_TRANSIT);
        assertThrows(BusinessConflictException.class, () -> parcels.updateStatus(id, IN_TRANSIT, CANCELLED));
        parcels.updateStatus(id, IN_TRANSIT, OUT_FOR_DELIVERY);
        parcels.updateStatus(id, OUT_FOR_DELIVERY, DELIVERED);
        assertThrows(BusinessConflictException.class, () -> parcels.updateStatus(id, DELIVERED, ACCEPTED));
        assertThat(parcels.getById(id).status()).isEqualTo(DELIVERED);
    }

    @Test
    void cancellationIsFinal() {
        Long id = parcels.create(parcel).id();
        parcels.updateStatus(id, REGISTERED, ACCEPTED);
        parcels.updateStatus(id, ACCEPTED, CANCELLED);
        assertThrows(BusinessConflictException.class, () -> parcels.updateStatus(id, CANCELLED, ACCEPTED));
        assertThrows(BusinessConflictException.class, () -> parcels.delete(id));
    }

    @Test
    void rejectsSameCityAndChangesToExistingRouteEndpoints() {
        var invalid = new RouteCreateRequest("Круг", "Москва", " москва ", "", 2, TEN);
        assertThrows(BusinessConflictException.class, () -> routes.create(invalid));
        var original = routes.create(route);
        var changed = new RouteUpdateRequest("Юг", "Москва", "Тула", "", 1, TEN, true);
        assertThrows(BusinessConflictException.class, () -> routes.update(original.id(), changed));
        assertThat(routes.getById(original.id())).isEqualTo(original);
    }

    @Test
    void filtersRoutesByActivityAndCities() {
        var original = routes.create(route);
        assertThat(original.active()).isTrue();
        var changed = new RouteUpdateRequest("Экспресс", "Москва", "Казань", "", 3, TEN, false);
        var disabled = routes.update(original.id(), changed);
        assertThat(routes.getAll(null, null, true)).isEmpty();
        assertThat(routes.getAll("москва", "Казань", false)).containsExactly(disabled);
        assertThat(routes.getAll(null, "Тула", null)).isEmpty();
    }
}
