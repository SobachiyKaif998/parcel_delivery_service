package com.example.parceldelivery.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "delivery_routes")
public class DeliveryRoute {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    private String originCity;
    private String destinationCity;
    private String description;
    private Integer estimatedDays;
    @Column(precision = 9, scale = 3)
    private BigDecimal maxWeight;
    private boolean active;

    protected DeliveryRoute() {}

    public DeliveryRoute(Long id, String name, String originCity,
            String destinationCity, String description, Integer estimatedDays,
            BigDecimal maxWeight, boolean active) {
        this.id = id;
        this.name = name;
        this.originCity = originCity;
        this.destinationCity = destinationCity;
        this.description = description;
        this.estimatedDays = estimatedDays;
        this.maxWeight = maxWeight;
        this.active = active;
    }

    public Long id() { return id; }
    public String name() { return name; }
    public String originCity() { return originCity; }
    public String destinationCity() { return destinationCity; }
    public String description() { return description; }
    public Integer estimatedDays() { return estimatedDays; }
    public BigDecimal maxWeight() { return maxWeight; }
    public boolean active() { return active; }
}
