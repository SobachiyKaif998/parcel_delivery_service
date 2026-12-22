package com.example.parceldelivery;

import java.sql.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.TimeUnit;
import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.producer.*;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Execute explicitly after the LR4.2 collection on a running local installation. */
class KafkaReplayIT {
    @Test void bothConsumersCommitOffsetsWithoutRepeatingTheirEffect() throws Exception {
        String server = "127.0.0.1:59092";
        var config = Map.<String, Object>of("bootstrap.servers", server, "max.block.ms", 10000);
        try (var db = DriverManager.getConnection("jdbc:postgresql://127.0.0.1:55432/parcels",
                        "parcel", System.getenv().getOrDefault("DB_PASSWORD", "parcel_local"));
             var admin = Admin.create(Map.of("bootstrap.servers", server, "default.api.timeout.ms", 8000, "request.timeout.ms", 4000));
             var producer = new KafkaProducer<String, String>(config, new StringSerializer(), new StringSerializer())) {
            replay(db, admin, producer, "ParcelRegistered", "parcel.registered.v1", "delivery-intake-v1");
            replay(db, admin, producer, "ParcelDelivered", "parcel.delivered.v1", "parcel-confirmations-v1");
        }
    }

    private void replay(Connection db, Admin admin, KafkaProducer<String, String> producer,
            String kind, String topic, String group) throws Exception {
        try (var query = db.prepareStatement("""
                select o.event_id,o.parcel_id,o.payload,i.received_at
                from event_outbox o join event_inbox i using(event_id)
                where o.kind=? and o.published_at is not null order by o.created_at desc limit 1
                """)) {
            query.setString(1, kind);
            try (var row = query.executeQuery()) {
                assertTrue(row.next(), "Run LR4_student2 Postman collection first");
                var record = new ProducerRecord<>(topic, row.getString(2), row.getString(3));
                var written = producer.send(record).get(12, TimeUnit.SECONDS);
                var partition = new TopicPartition(topic, written.partition());
                long deadline = System.nanoTime() + Duration.ofSeconds(20).toNanos();
                while (true) {
                    var offsets = admin.listConsumerGroupOffsets(group).partitionsToOffsetAndMetadata()
                            .get(5, TimeUnit.SECONDS);
                    if (offsets.containsKey(partition) && offsets.get(partition).offset() > written.offset()) break;
                    assertTrue(System.nanoTime() < deadline, "No consumer acknowledgement: " + kind);
                    Thread.sleep(200);
                }
                try (var check = db.prepareStatement("""
                        select event_id, received_at from event_inbox where kind=? and parcel_id=?
                        """)) {
                    check.setString(1, kind);
                    check.setLong(2, row.getLong(2));
                    try (var again = check.executeQuery()) {
                        assertTrue(again.next());
                        assertEquals(row.getString(1), again.getString(1));
                        assertEquals(row.getTimestamp(4), again.getTimestamp(2));
                        assertFalse(again.next(), "Duplicate projection");
                    }
                }
            }
        }
    }
}
