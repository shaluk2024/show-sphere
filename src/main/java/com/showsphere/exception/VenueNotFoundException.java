package com.showsphere.exception;

public class VenueNotFoundException extends RuntimeException {
    public VenueNotFoundException(Long venueId) {
        super("Venue not found with ID: " + venueId);
    }
}
