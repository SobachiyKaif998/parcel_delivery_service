package com.example.parceldelivery;

import com.example.parceldelivery.dto.request.*;
import com.example.parceldelivery.service.*;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@AutoConfigureMockMvc
class ParcelDatabaseTest {
    @Autowired ParcelService parcels;
    @Autowired DeliveryRouteService routes;
    @Autowired JdbcTemplate db;
    @Autowired TransactionTemplate tx;

    @Test void registrationIsRolledBackWithTheRoute() {
        long[] ids = new long[2];
        assertThrows(IllegalStateException.class, () -> tx.executeWithoutResult(status -> {
            ids[0] = routes.create(new RouteCreateRequest("A-B", "A", "B", null, 2, BigDecimal.TEN)).id();
            ids[1] = parcels.create(new ParcelCreateRequest("A", "1234567", "A", "1",
                    "B", "7654321", "B", "2", BigDecimal.ONE, BigDecimal.ONE,
                    BigDecimal.ONE, BigDecimal.ONE)).id();
            throw new IllegalStateException("cancel batch");
        }));
        assertTrue(ids[0] > 0 && ids[1] > 0);
        assertEquals(0, db.queryForObject("select count(*) from delivery_routes where id=?", Integer.class, ids[0]));
        assertEquals(0, db.queryForObject("select count(*) from parcels where id=?", Integer.class, ids[1]));
    }

    @Test void databaseEnforcesPositiveWeightEvenWithoutHttp() {
        assertThrows(DataIntegrityViolationException.class,
                () -> db.update("""
                insert into delivery_routes(name,origin_city,destination_city,estimated_days,max_weight,active)
                values ('Invalid','A','B',1,0,true)
                """));
    }
}
