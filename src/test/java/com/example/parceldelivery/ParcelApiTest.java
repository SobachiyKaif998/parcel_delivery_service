package com.example.parceldelivery;

import com.example.parceldelivery.service.ParcelService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static com.example.parceldelivery.entity.ParcelStatus.ACCEPTED;
import static com.example.parceldelivery.entity.ParcelStatus.REGISTERED;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class ParcelApiTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired ParcelService parcels;

    private static final String PARCEL = """
            {
              "senderName": "Иван Иванов",
              "senderPhone": "+79990000001",
              "senderCity": "Москва",
              "senderAddress": "ул. Примерная, 10",
              "recipientName": "Анна Петрова",
              "recipientPhone": "+79990000002",
              "recipientCity": "Казань",
              "recipientAddress": "ул. Примерная, 20",
              "weight": 3.5,
              "length": 30,
              "width": 20,
              "height": 15
            }
            """;
    private static final String ROUTE = """
            {
              "name": "Москва — Казань",
              "originCity": "Москва",
              "destinationCity": "Казань",
              "description": "Наземная доставка",
              "estimatedDays": 3,
              "maxWeight": 20
            }
            """;

    private String register() throws Exception {
        return mvc.perform(post("/api/parcels").contentType(APPLICATION_JSON).content(PARCEL))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", startsWith("/api/parcels/")))
                .andExpect(jsonPath("$.status").value("REGISTERED"))
                .andExpect(jsonPath("$.trackingNumber").isNotEmpty())
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andReturn().getResponse().getHeader("Location");
    }

    @Test
    void parcelLifecycle() throws Exception {
        String path = register();
        mvc.perform(get(path)).andExpect(status().isOk()).andExpect(jsonPath("$.senderCity").value("Москва"));
        mvc.perform(get("/api/parcels").param("status", "REGISTERED").param("recipientCity", "казань"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[*].senderCity", hasItem("Москва")));
        mvc.perform(put(path).contentType(APPLICATION_JSON).content(PARCEL.replace("3.5", "4.2")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.weight").value(4.2));
        mvc.perform(delete(path)).andExpect(status().isNoContent()).andExpect(content().string(""));
        mvc.perform(get(path)).andExpect(status().isNotFound()).andExpect(jsonPath("$.path").value(path));
    }

    @Test
    void reportsFieldErrorsAndRejectsClientStatus() throws Exception {
        String invalid = PARCEL.replace("3.5", "-1").replace("+79990000001", "abc").replace("Иван Иванов", " ");
        mvc.perform(post("/api/parcels").contentType(APPLICATION_JSON).content(invalid))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.weight").exists())
                .andExpect(jsonPath("$.fieldErrors.senderPhone").exists())
                .andExpect(jsonPath("$.fieldErrors.senderName").exists());
        mvc.perform(post("/api/parcels").contentType(APPLICATION_JSON)
                        .content(PARCEL.replace("{", "{\"status\":\"DELIVERED\",")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void handlesInvalidFilterIdBodyAndMethod() throws Exception {
        mvc.perform(get("/api/parcels").param("status", "BAD"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value(endsWith("status")));
        mvc.perform(put("/api/parcels/1").contentType(APPLICATION_JSON).content(PARCEL.replace("3.5", "-1")))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.weight").exists());
        mvc.perform(get("/api/routes/-1")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.id").exists());
        mvc.perform(get("/api/routes/xyz")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/routes").contentType(APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400));
        mvc.perform(delete("/api/routes/1")).andExpect(status().isMethodNotAllowed());
    }

    @Test
    void deliveryPreventsPutAndDelete() throws Exception {
        String path = register();
        Long id = Long.valueOf(path.substring(path.lastIndexOf('/') + 1));
        parcels.updateStatus(id, REGISTERED, ACCEPTED);
        mvc.perform(put(path).contentType(APPLICATION_JSON).content(PARCEL)).andExpect(status().isConflict());
        mvc.perform(delete(path)).andExpect(status().isConflict()).andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void routeLifecycleAndBusinessConflicts() throws Exception {
        String path = mvc.perform(post("/api/routes").contentType(APPLICATION_JSON).content(ROUTE))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.active").value(true))
                .andReturn().getResponse().getHeader("Location");
        mvc.perform(get(path)).andExpect(status().isOk()).andExpect(jsonPath("$.estimatedDays").value(3));
        ObjectNode update = mapper.readValue(ROUTE, ObjectNode.class);
        update.put("active", false);
        mvc.perform(put(path).contentType(APPLICATION_JSON).content(update.toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.active").value(false));
        mvc.perform(get("/api/routes").param("active", "false").param("originCity", "Москва"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[*].destinationCity", hasItem("Казань")));
        mvc.perform(put(path).contentType(APPLICATION_JSON).content(update.toString().replace("Казань", "Тула")))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/routes").contentType(APPLICATION_JSON).content(ROUTE.replace("Казань", "Москва")))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.status").value(409));
    }
}
