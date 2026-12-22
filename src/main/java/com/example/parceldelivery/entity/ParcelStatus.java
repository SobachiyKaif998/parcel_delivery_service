package com.example.parceldelivery.entity;

public enum ParcelStatus {
    REGISTERED, ACCEPTED, IN_TRANSIT, OUT_FOR_DELIVERY, DELIVERED, CANCELLED;

    public boolean canTransitionTo(ParcelStatus next) {
        return switch (this) {
            case REGISTERED -> next == ACCEPTED;
            case ACCEPTED -> next == IN_TRANSIT || next == CANCELLED;
            case IN_TRANSIT -> next == OUT_FOR_DELIVERY;
            case OUT_FOR_DELIVERY -> next == DELIVERED;
            case DELIVERED, CANCELLED -> false;
        };
    }
}
