package com.showsphere.exception;

public class SeatAlreadyLockedException extends RuntimeException {
    public SeatAlreadyLockedException(Long seatId) {
        super("Seat " + seatId + " is currently locked by another user. Please choose a different seat.");
    }
}
