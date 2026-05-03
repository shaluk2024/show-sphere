package com.showsphere.model.enums;

public enum BookingStatus {
    PENDING,        // Seats locked in Redis, payment not yet done
    CONFIRMED,      // Payment successful
    CANCELLED,      // User cancelled
    EXPIRED,        // Lock TTL expired before payment
    FAILED          // Payment failed
}
