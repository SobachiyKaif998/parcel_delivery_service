package com.example.parceldelivery.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "parcels")
public class Parcel {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String trackingNumber;
    private String senderName;
    private String senderPhone;
    private String senderCity;
    private String senderAddress;
    private String recipientName;
    private String recipientPhone;
    private String recipientCity;
    private String recipientAddress;
    @Column(precision = 9, scale = 3)
    private BigDecimal weight;
    @Column(precision = 9, scale = 3)
    private BigDecimal length;
    @Column(precision = 9, scale = 3)
    private BigDecimal width;
    @Column(precision = 9, scale = 3)
    private BigDecimal height;
    @Enumerated(EnumType.STRING)
    private ParcelStatus status;
    private Instant createdAt;

    protected Parcel() {}

    public Parcel(Long id, String trackingNumber, String senderName,
            String senderPhone, String senderCity, String senderAddress,
            String recipientName, String recipientPhone, String recipientCity,
            String recipientAddress, BigDecimal weight, BigDecimal length,
            BigDecimal width, BigDecimal height, ParcelStatus status,
            Instant createdAt) {
        this.id = id;
        this.trackingNumber = trackingNumber;
        this.senderName = senderName;
        this.senderPhone = senderPhone;
        this.senderCity = senderCity;
        this.senderAddress = senderAddress;
        this.recipientName = recipientName;
        this.recipientPhone = recipientPhone;
        this.recipientCity = recipientCity;
        this.recipientAddress = recipientAddress;
        this.weight = weight;
        this.length = length;
        this.width = width;
        this.height = height;
        this.status = status;
        this.createdAt = createdAt;
    }

    public Long id() { return id; }
    public String trackingNumber() { return trackingNumber; }
    public String senderName() { return senderName; }
    public String senderPhone() { return senderPhone; }
    public String senderCity() { return senderCity; }
    public String senderAddress() { return senderAddress; }
    public String recipientName() { return recipientName; }
    public String recipientPhone() { return recipientPhone; }
    public String recipientCity() { return recipientCity; }
    public String recipientAddress() { return recipientAddress; }
    public BigDecimal weight() { return weight; }
    public BigDecimal length() { return length; }
    public BigDecimal width() { return width; }
    public BigDecimal height() { return height; }
    public ParcelStatus status() { return status; }
    public Instant createdAt() { return createdAt; }

    public Parcel withStatus(ParcelStatus newStatus) {
        return new Parcel(id, trackingNumber, senderName, senderPhone, senderCity, senderAddress,
                recipientName, recipientPhone, recipientCity, recipientAddress,
                weight, length, width, height, newStatus, createdAt);
    }
}
