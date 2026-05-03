package com.showsphere.exception;

public class BookingExpiredException extends RuntimeException {
    public BookingExpiredException(String reference) {
        super("Booking " + reference + " has expired. Please start a new booking.");
    }
}
