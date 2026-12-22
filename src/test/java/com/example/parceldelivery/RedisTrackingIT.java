package com.example.parceldelivery;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.lettuce.core.RedisClient;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Explicit live check against the local demo app. Imports no Spring test context. */
class RedisTrackingIT {
    private final HttpClient http = HttpClient.newHttpClient();
    private final ObjectMapper json = new ObjectMapper();

    private HttpResponse<String> send(String method, String path, String body, int expected) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:8080/api/" + path))
                .timeout(Duration.ofSeconds(10)).header("Content-Type", "application/json")
                .method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(body)).build();
        var response = http.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(expected, response.statusCode(), response.body());
        return response;
    }

    @Test void ttlAndBothAliasesFollowCommit() throws Exception {
        var parcel = json.readTree(send("POST", "parcels", """
                {"senderName":"A","senderPhone":"1234567","senderCity":"ABC","senderAddress":"1",
                 "recipientName":"B","recipientPhone":"1234568","recipientCity":"XYZ","recipientAddress":"2",
                 "weight":1,"length":2,"width":3,"height":4}
                """, 201).body());
        var id = parcel.get("id").asLong();
        var number = parcel.get("trackingNumber").asText();
        var a = "parcels/" + id + "/tracking";
        var b = "tracking/" + number;
        var client = RedisClient.create("redis://127.0.0.1:56379");
        try (var connection = client.connect()) {
            var redis = connection.sync();
            for (var path : List.of(a, b)) {
                for (String expected : List.of("MISS", "HIT")) {
                    var response = send("GET", path, null, 200);
                    assertEquals(expected, response.headers().firstValue("X-Cache").orElseThrow());
                }
            }
            String key = "pd:v1:tracking:id:" + id;
            String alias = "pd:v1:tracking:no:" + number;
            assertTrue(redis.ttl(key) > 0 && redis.ttl(key) <= 20);
            assertTrue(redis.ttl(alias) > 0 && redis.ttl(alias) <= 20);
            // Only expire our own fixture; avoid sleeping for 20 seconds.
            redis.pexpire(key, 1);
            Thread.sleep(50);
            assertEquals("MISS", send("GET", a, null, 200).headers().firstValue("X-Cache").orElseThrow());
            send("DELETE", "parcels/" + id, null, 204);
            assertEquals(0L, redis.exists(key, alias));
            send("GET", b, null, 404);
        } finally {
            client.shutdown();
        }
    }
}
