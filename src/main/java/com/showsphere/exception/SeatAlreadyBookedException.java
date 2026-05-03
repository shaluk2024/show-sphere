package com.showsphere.exception;

public class SeatAlreadyBookedException extends RuntimeException {
    public SeatAlreadyBookedException(Long seatId) {
        super("Seat " + seatId + " has already been booked.");
    }
}
