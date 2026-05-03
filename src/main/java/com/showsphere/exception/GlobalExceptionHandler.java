package com.showsphere.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    // ---- Domain Exceptions ----

    @ExceptionHandler(ShowNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleShowNotFound(ShowNotFoundException ex) {
        return buildError(HttpStatus.NOT_FOUND, ex.getMessage(), "SHOW_NOT_FOUND");
    }

    @ExceptionHandler(SeatAlreadyLockedException.class)
    public ResponseEntity<ErrorResponse> handleSeatLocked(SeatAlreadyLockedException ex) {
        return buildError(HttpStatus.CONFLICT, ex.getMessage(), "SEAT_LOCKED");
    }

    @ExceptionHandler(SeatAlreadyBookedException.class)
    public ResponseEntity<ErrorResponse> handleSeatBooked(SeatAlreadyBookedException ex) {
        return buildError(HttpStatus.CONFLICT, ex.getMessage(), "SEAT_ALREADY_BOOKED");
    }

    @ExceptionHandler(BookingNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleBookingNotFound(BookingNotFoundException ex) {
        return buildError(HttpStatus.NOT_FOUND, ex.getMessage(), "BOOKING_NOT_FOUND");
    }

    @ExceptionHandler(BookingExpiredException.class)
    public ResponseEntity<ErrorResponse> handleBookingExpired(BookingExpiredException ex) {
        return buildError(HttpStatus.GONE, ex.getMessage(), "BOOKING_EXPIRED");
    }

    @ExceptionHandler(MaxSeatsExceededException.class)
    public ResponseEntity<ErrorResponse> handleMaxSeats(MaxSeatsExceededException ex) {
        return buildError(HttpStatus.BAD_REQUEST, ex.getMessage(), "MAX_SEATS_EXCEEDED");
    }

    @ExceptionHandler(PaymentFailedException.class)
    public ResponseEntity<ErrorResponse> handlePaymentFailed(PaymentFailedException ex) {
        log.error("Payment failed: {}", ex.getMessage());
        return buildError(HttpStatus.PAYMENT_REQUIRED, ex.getMessage(), "PAYMENT_FAILED");
    }

    @ExceptionHandler(VenueNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleVenueNotFound(VenueNotFoundException ex) {
        return buildError(HttpStatus.NOT_FOUND, ex.getMessage(), "VENUE_NOT_FOUND");
    }

    // ---- Security ----

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(AccessDeniedException ex) {
        return buildError(HttpStatus.FORBIDDEN, "You do not have permission to perform this action.", "ACCESS_DENIED");
    }

    // ---- Validation ----

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> fieldErrors = new HashMap<>();
        for (FieldError fe : ex.getBindingResult().getFieldErrors()) {
            fieldErrors.put(fe.getField(), fe.getDefaultMessage());
        }
        ErrorResponse error = ErrorResponse.builder()
                .timestamp(LocalDateTime.now())
                .status(HttpStatus.BAD_REQUEST.value())
                .error("VALIDATION_FAILED")
                .message("Request validation failed")
                .fieldErrors(fieldErrors)
                .build();
        return ResponseEntity.badRequest().body(error);
    }

    // ---- Catch-all ----

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGeneric(Exception ex) {
        log.error("Unhandled exception: ", ex);
        return buildError(HttpStatus.INTERNAL_SERVER_ERROR,
                "An unexpected error occurred. Please try again later.", "INTERNAL_ERROR");
    }

    // ---- Helper ----

    private ResponseEntity<ErrorResponse> buildError(HttpStatus status, String message, String errorCode) {
        ErrorResponse error = ErrorResponse.builder()
                .timestamp(LocalDateTime.now())
                .status(status.value())
                .error(errorCode)
                .message(message)
                .build();
        return ResponseEntity.status(status).body(error);
    }
}
