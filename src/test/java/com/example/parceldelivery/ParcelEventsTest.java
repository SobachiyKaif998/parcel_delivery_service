package com.example.parceldelivery;

import com.example.parceldelivery.dto.request.ParcelCreateRequest;
import com.example.parceldelivery.events.*;
import com.example.parceldelivery.service.ParcelService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.support.TransactionTemplate;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@AutoConfigureMockMvc
class ParcelEventsTest {
    @Autowired EventStore store;
    @Autowired ObjectMapper json;
    @Autowired ParcelService parcels;
    @Autowired TransactionTemplate tx;

    private Long register() {
        return parcels.create(new ParcelCreateRequest("A", "1234567", "A", "1",
                "B", "7654321", "B", "2", BigDecimal.ONE, BigDecimal.ONE,
                BigDecimal.ONE, BigDecimal.ONE)).id();
    }

    @Test void registrationAndOutboxCommitTogether() {
        var row = store.progress(register()).getFirst();
        assertEquals(ParcelEvent.REGISTERED, row.type());
        assertNull(row.publishedAt());
        assertNull(row.receivedAt());
    }

    @Test void noOutboxAfterRollback() {
        Long id = tx.execute(status -> {
            Long created = register();
            assertEquals(1, store.progress(created).size());
            status.setRollbackOnly();
            return created;
        });
        assertTrue(store.progress(id).isEmpty());
    }

    @Test void completionIsAppliedOnlyOnceAndWrongKeysAreRejected() throws Exception {
        var event = new ParcelEvent(1, UUID.randomUUID(), ParcelEvent.DELIVERED, 500001L, 800001L, Instant.now());
        var payload = json.writeValueAsString(event);
        assertFalse(store.accept(ParcelEvent.DELIVERED, "wrong", payload));
        assertFalse(store.accept(ParcelEvent.REGISTERED, "500001", payload));
        assertFalse(store.accept(ParcelEvent.DELIVERED, "500001", "{}"));
        assertTrue(store.accept(ParcelEvent.DELIVERED, "500001", payload));
        assertFalse(store.accept(ParcelEvent.DELIVERED, "500001", payload));
    }
}
