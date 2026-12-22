package com.example.parceldelivery.events;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.slf4j.*;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.*;

@Repository
public class EventStore {
    private static final Logger log = LoggerFactory.getLogger(EventStore.class);
    private final JdbcTemplate db;
    private final ObjectMapper json;

    public EventStore(JdbcTemplate db, ObjectMapper json) {
        this.db = db;
        this.json = json;
    }

    // Synchronous application event: the outbox insert participates in the caller's JPA transaction.
    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    public void enqueue(ParcelEvent event) {
        try {
            db.update("""
                insert into event_outbox(event_id,kind,parcel_id,payload,created_at)
                values (?,?,?,?,?)
                """, event.eventId().toString(), event.type(), event.parcelId(),
                    json.writeValueAsString(event), Timestamp.from(event.occurredAt()));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Cannot serialize event", e);
        }
    }

    public record Pending(String id, String type, Long parcelId, String json) {}

    public List<Pending> pending() {
        return db.query("""
                select event_id,kind,parcel_id,payload from event_outbox
                where published_at is null order by created_at,event_id limit 25
                """, (rs, i) -> new Pending(rs.getString(1), rs.getString(2), rs.getLong(3), rs.getString(4)));
    }

    public void acknowledge(String id) {
        db.update("""
                update event_outbox set published_at=current_timestamp
                where event_id=? and published_at is null
                """, id);
    }

    // The inbox row IS the read model. An atomic insert both deduplicates and applies the effect.
    @Transactional
    public boolean accept(String expected, String key, String payload) {
        ParcelEvent event;
        try {
            event = json.readValue(payload, ParcelEvent.class);
            if (event == null || !expected.equals(event.type()) || !event.parcelId().toString().equals(key)) {
                throw new IllegalArgumentException("Wrong topic or key");
            }
        } catch (JsonProcessingException | IllegalArgumentException e) {
            log.warn("Rejected malformed {} message", expected);
            return false;
        }
        int inserted = db.update("""
                insert into event_inbox(event_id,kind,parcel_id,delivery_id,occurred_at)
                values (?,?,?,?,?) on conflict do nothing
                """, event.eventId().toString(), event.type(), event.parcelId(),
                event.deliveryId(), Timestamp.from(event.occurredAt()));
        log.info("{} {} eventId={} parcelId={}", inserted == 1 ? "Applied" : "Duplicate",
                event.type(), event.eventId(), event.parcelId());
        return inserted == 1;
    }

    public record Progress(UUID eventId, String type, Long parcelId, Long deliveryId,
                           Instant occurredAt, Instant publishedAt, Instant receivedAt) {}

    public List<Progress> progress(Long parcelId) {
        return db.query("""
                select o.event_id,o.kind,o.parcel_id,i.delivery_id,o.created_at,o.published_at,i.received_at
                from event_outbox o left join event_inbox i on i.event_id=o.event_id
                where o.parcel_id=? order by o.created_at, o.kind desc
                """, (rs, i) -> new Progress(UUID.fromString(rs.getString(1)), rs.getString(2),
                rs.getLong(3), rs.getObject(4, Long.class), instant(rs.getTimestamp(5)),
                instant(rs.getTimestamp(6)), instant(rs.getTimestamp(7))), parcelId);
    }

    private static Instant instant(Timestamp value) { return value == null ? null : value.toInstant(); }
}
