package com.showsphere.exception;

public class MaxSeatsExceededException extends RuntimeException {
    public MaxSeatsExceededException(int max) {
        super("Cannot book more than " + max + " seats in a single booking.");
    }
}
