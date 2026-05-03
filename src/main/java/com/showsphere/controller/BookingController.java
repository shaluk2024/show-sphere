package com.showsphere.controller;

import com.showsphere.model.dto.BookingRequest;
import com.showsphere.model.dto.BookingResponse;
import com.showsphere.model.dto.PaymentRequest;
import com.showsphere.service.BookingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
class BookingController {

    private final BookingService bookingService;

    /**
     * Step 1: Initiate booking - lock seats, create PENDING booking.
     * User must be authenticated (ROLE_USER or ROLE_ADMIN).
     */
    @PostMapping("/initiate")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<BookingResponse> initiateBooking(
            @Valid @RequestBody BookingRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        BookingResponse response = bookingService.initiateBooking(request, jwt);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Step 2: Confirm booking - process payment, finalize.
     */
    @PostMapping("/confirm")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<BookingResponse> confirmBooking(
            @Valid @RequestBody PaymentRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(bookingService.confirmBooking(request, jwt));
    }

    /**
     * Cancel a booking.
     */
    @DeleteMapping("/{bookingReference}")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<Void> cancelBooking(
            @PathVariable String bookingReference,
            @AuthenticationPrincipal Jwt jwt) {
        bookingService.cancelBooking(bookingReference, jwt);
        return ResponseEntity.noContent().build();
    }

    /**
     * Get current user's booking history.
     */
    @GetMapping("/my")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<List<BookingResponse>> getMyBookings(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(bookingService.getUserBookings(jwt));
    }
}
