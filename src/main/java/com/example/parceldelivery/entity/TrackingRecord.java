package com.example.parceldelivery.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "tracking_records")
public class TrackingRecord {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "delivery_id", insertable = false, updatable = false)
    private Delivery delivery;
    @Column(name = "delivery_id")
    private Long deliveryId;
    @Enumerated(EnumType.STRING)
    private ParcelStatus status;
    private String location;
    private String description;
    @Column(name = "occurred_at")
    private Instant timestamp;

    protected TrackingRecord() {}

    public TrackingRecord(Long id, Long deliveryId, ParcelStatus status,
            String location, String description, Instant timestamp) {
        this.id = id;
        this.deliveryId = deliveryId;
        this.status = status;
        this.location = location;
        this.description = description;
        this.timestamp = timestamp;
    }

    public Long id() { return id; }
    public Long deliveryId() { return deliveryId; }
    public ParcelStatus status() { return status; }
    public String location() { return location; }
    public String description() { return description; }
    public Instant timestamp() { return timestamp; }
}
