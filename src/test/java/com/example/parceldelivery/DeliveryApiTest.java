package com.example.parceldelivery;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class DeliveryApiTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;

    private static final String PARCEL = """
            {"senderName":"Ivan","senderPhone":"+79990000001","senderCity":"Moscow","senderAddress":"Address 1",
            "recipientName":"Anna","recipientPhone":"+79990000002","recipientCity":"Kazan","recipientAddress":"Address 2",
            "weight":3.5,"length":30,"width":20,"height":15}
            """;
    private static final String ROUTE = """
            {"name":"Moscow - Kazan","originCity":"Moscow","destinationCity":"Kazan",
            "description":"Ground delivery","estimatedDays":3,"maxWeight":20}
            """;
    private JsonNode parcel() throws Exception {
        return mapper.readTree(mvc.perform(post("/api/parcels").contentType(MediaType.APPLICATION_JSON).content(PARCEL))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
    }
    private long route(String json) throws Exception {
        return mapper.readTree(mvc.perform(post("/api/routes").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("id").asLong();
    }
    private String body(long p, long r) { return "{\"parcelId\":" + p + ",\"routeId\":" + r + "}"; }
    private long delivery(long p, long r) throws Exception {
        return mapper.readTree(mvc.perform(post("/api/deliveries").contentType(MediaType.APPLICATION_JSON).content(body(p, r)))
                .andExpect(status().isCreated()).andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.status").value("ACCEPTED"))
                .andReturn().getResponse().getContentAsString()).get("id").asLong();
    }
    private String change(String status, String location) {
        return "{\"status\":\"" + status + "\",\"location\":\"" + location + "\"}";
    }
    private void update(long id, String next, String city) throws Exception {
        mvc.perform(patch("/api/deliveries/{id}/status", id).contentType(MediaType.APPLICATION_JSON).content(change(next, city)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value(next));
    }

    @Test
    void fullLifecycleAndTrackingAcrossBothModules() throws Exception {
        var p = parcel();
        long pid = p.get("id").asLong();
        String number = p.get("trackingNumber").asText();
        mvc.perform(get("/api/tracking/{number}", number)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REGISTERED")).andExpect(jsonPath("$.history").isEmpty());
        long rid = route(ROUTE);
        long id = delivery(pid, rid);
        mvc.perform(get("/api/deliveries/{id}", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.estimatedDeliveryDate").isString());
        mvc.perform(get("/api/deliveries").param("parcelId", "" + pid).param("routeId", "" + rid).param("status", "ACCEPTED"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/parcels/{id}", pid)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACCEPTED"));
        mvc.perform(get("/api/parcels/{id}/tracking", pid)).andExpect(status().isOk())
                .andExpect(jsonPath("$.history.length()").value(1)).andExpect(jsonPath("$.history[0].status").value("ACCEPTED"));
        update(id, "IN_TRANSIT", "Moscow");
        update(id, "OUT_FOR_DELIVERY", "Kazan");
        update(id, "DELIVERED", "Kazan");
        mvc.perform(get("/api/deliveries/{id}", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.dispatchedAt").isString()).andExpect(jsonPath("$.deliveredAt").isString());
        mvc.perform(get("/api/tracking/{number}", number)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DELIVERED")).andExpect(jsonPath("$.history.length()").value(4))
                .andExpect(jsonPath("$.history[1].status").value("IN_TRANSIT"))
                .andExpect(jsonPath("$.history[3].status").value("DELIVERED"))
                .andExpect(jsonPath("$.senderPhone").doesNotExist()).andExpect(jsonPath("$.recipientAddress").doesNotExist());
    }

    @Test
    void validationAndUnknownJsonFieldsReturn400() throws Exception {
        mvc.perform(post("/api/deliveries").contentType(MediaType.APPLICATION_JSON).content("{\"parcelId\":-1}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.parcelId").exists())
                .andExpect(jsonPath("$.fieldErrors.routeId").exists());
        mvc.perform(post("/api/deliveries").contentType(MediaType.APPLICATION_JSON).content("{\"parcelId\":1,\"routeId\":1,\"status\":\"DELIVERED\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(patch("/api/deliveries/1/status").contentType(MediaType.APPLICATION_JSON).content(change("UNKNOWN", "Moscow")))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.status").exists());
        mvc.perform(patch("/api/deliveries/1/status").contentType(MediaType.APPLICATION_JSON).content(change("IN_TRANSIT", " ")))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.location").exists());
        mvc.perform(get("/api/deliveries/-1")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/deliveries").param("status", "UNKNOWN")).andExpect(status().isBadRequest());
    }

    @Test
    void missingResourcesReturn404() throws Exception {
        long pid = parcel().get("id").asLong();
        long rid = route(ROUTE);
        mvc.perform(post("/api/deliveries").contentType(MediaType.APPLICATION_JSON).content(body(999999999L, rid)))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/deliveries").contentType(MediaType.APPLICATION_JSON).content(body(pid, 999999999L)))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/deliveries/999999999")).andExpect(status().isNotFound());
        mvc.perform(get("/api/parcels/999999999/tracking")).andExpect(status().isNotFound());
        mvc.perform(get("/api/tracking/UNKNOWN")).andExpect(status().isNotFound());
    }

    @Test
    void businessConflictsLeaveStateAndHistoryUnchanged() throws Exception {
        long pid = parcel().get("id").asLong();
        long wrong = route(ROUTE.replace("Kazan", "Tver"));
        long light = route(ROUTE.replace("20", "2"));
        for (long rid : new long[]{wrong, light}) {
            mvc.perform(post("/api/deliveries").contentType(MediaType.APPLICATION_JSON).content(body(pid, rid)))
                    .andExpect(status().isConflict());
        }
        long rid = route(ROUTE);
        String inactive = ROUTE.strip().replaceFirst("}$", ",\"active\":false}");
        mvc.perform(put("/api/routes/{id}", rid).contentType(MediaType.APPLICATION_JSON).content(inactive)).andExpect(status().isOk());
        mvc.perform(post("/api/deliveries").contentType(MediaType.APPLICATION_JSON).content(body(pid, rid))).andExpect(status().isConflict());
        mvc.perform(get("/api/parcels/{id}/tracking", pid)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REGISTERED")).andExpect(jsonPath("$.history").isEmpty());
        long active = route(ROUTE);
        long id = delivery(pid, active);
        mvc.perform(post("/api/deliveries").contentType(MediaType.APPLICATION_JSON).content(body(pid, active))).andExpect(status().isConflict());
        mvc.perform(patch("/api/deliveries/{id}/status", id).contentType(MediaType.APPLICATION_JSON).content(change("DELIVERED", "Kazan")))
                .andExpect(status().isConflict());
        mvc.perform(delete("/api/parcels/{id}", pid)).andExpect(status().isConflict());
        mvc.perform(put("/api/parcels/{id}", pid).contentType(MediaType.APPLICATION_JSON).content(PARCEL)).andExpect(status().isConflict());
        mvc.perform(get("/api/parcels/{id}/tracking", pid)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED")).andExpect(jsonPath("$.history.length()").value(1));
    }

    @Test
    void cancellationPreservesTrackingAndCannotBeReopened() throws Exception {
        long pid = parcel().get("id").asLong();
        long rid = route(ROUTE);
        long id = delivery(pid, rid);
        update(id, "CANCELLED", "Moscow");
        mvc.perform(get("/api/parcels/{id}/tracking", pid)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED")).andExpect(jsonPath("$.history.length()").value(2));
        mvc.perform(patch("/api/deliveries/{id}/status", id).contentType(MediaType.APPLICATION_JSON).content(change("IN_TRANSIT", "Moscow")))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/deliveries").contentType(MediaType.APPLICATION_JSON).content(body(pid, rid)))
                .andExpect(status().isConflict());
    }
}

