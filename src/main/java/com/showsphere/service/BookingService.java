package com.showsphere.service;

import com.showsphere.exception.*;
import com.showsphere.model.dto.*;
import com.showsphere.entity.*;
import com.showsphere.model.enums.BookingStatus;
import com.showsphere.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * BookingService
 *
 * Core booking orchestration:
 * 1. Lock seats in Redis (atomic, no race conditions)
 * 2. Create PENDING booking in DB (pessimistic write lock on seats)
 * 3. Process payment (async)
 * 4. Confirm/fail booking
 * 5. Send notification (async, separate thread pool)
 * 6. Scheduled cleanup of expired bookings
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class BookingService {

    private final BookingRepository bookingRepository;
    private final ShowRepository showRepository;
    private final SeatRepository seatRepository;
    private final SeatLockService seatLockService;
    private final NotificationService notificationService;
    private final PaymentService paymentService;

    @Value("${showsphere.booking.max-seats-per-booking:10}")
    private int maxSeatsPerBooking;

    @Value("${showsphere.booking.booking-expiry-minutes:10}")
    private int bookingExpiryMinutes;

    // ==========================================
    // STEP 1: Initiate Booking (lock seats)
    // ==========================================

    @Transactional
    public BookingResponse initiateBooking(BookingRequest request, Jwt jwt) {
        String userId = jwt.getSubject();
        String userEmail = jwt.getClaimAsString("email");

        // Validate seat count
        if (request.getSeatIds().size() > maxSeatsPerBooking) {
            throw new MaxSeatsExceededException(maxSeatsPerBooking);
        }

        // Fetch show (with pessimistic read lock for seat validation)
        Show show = showRepository.findByIdWithLock(request.getShowId())
                .orElseThrow(() -> new ShowNotFoundException(request.getShowId()));

        if (!show.getActive()) {
            throw new ShowNotFoundException(request.getShowId());
        }

        // Check seats are not already DB-booked (pessimistic write lock)
        List<Long> bookedSeatIds = bookingRepository
                .findConfirmedSeatIdsForShow(request.getShowId(), request.getSeatIds());
        if (!bookedSeatIds.isEmpty()) {
            throw new SeatAlreadyBookedException(bookedSeatIds.get(0));
        }

        // Lock seats in Redis (atomic - throws if any seat is taken)
        seatLockService.lockSeats(request.getShowId(), request.getSeatIds(), userId);

        try {
            // Calculate total amount
            List<Seat> seats = seatRepository.findAllById(request.getSeatIds());
            BigDecimal total = calculateTotal(show.getBasePrice(), seats);

            // Create PENDING booking
            Booking booking = Booking.builder()
                    .bookingReference(generateReference())
                    .userId(userId)
                    .userEmail(userEmail)
                    .show(show)
                    .seatIds(request.getSeatIds())
                    .totalAmount(total)
                    .status(BookingStatus.PENDING)
                    .expiresAt(LocalDateTime.now().plusMinutes(bookingExpiryMinutes))
                    .build();

            booking = bookingRepository.save(booking);
            log.info("Booking initiated: {} for user: {}", booking.getBookingReference(), userId);

            return mapToResponse(booking, seats, show);

        } catch (Exception ex) {
            // If DB save fails, release Redis locks
            seatLockService.releaseSeats(request.getShowId(), request.getSeatIds());
            throw ex;
        }
    }

    // ==========================================
    // STEP 2: Confirm Booking (process payment)
    // ==========================================

    @Transactional
    public BookingResponse confirmBooking(PaymentRequest request, Jwt jwt) {
        String userId = jwt.getSubject();

        Booking booking = bookingRepository.findByBookingReference(request.getBookingReference())
                .orElseThrow(() -> new BookingNotFoundException(request.getBookingReference()));

        // Ownership check
        if (!booking.getUserId().equals(userId)) {
            throw new AccessDeniedException("You do not own this booking.");
        }

        // Expiry check
        if (booking.getExpiresAt().isBefore(LocalDateTime.now())) {
            booking.setStatus(BookingStatus.EXPIRED);
            bookingRepository.save(booking);
            seatLockService.releaseSeats(booking.getShow().getId(), booking.getSeatIds());
            throw new BookingExpiredException(request.getBookingReference());
        }

        // Process payment (throws PaymentFailedException on failure)
        String transactionId = paymentService.processPayment(
                request.getPaymentToken(), booking.getTotalAmount());

        // Confirm booking
        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setPaymentTransactionId(transactionId);
        booking.setExpiresAt(null);
        bookingRepository.save(booking);

        // Release Redis seat locks (DB booking is now the source of truth)
        seatLockService.releaseSeats(booking.getShow().getId(), booking.getSeatIds());

        // Send confirmation async (fire-and-forget, non-blocking)
        sendBookingConfirmationAsync(booking);

        log.info("Booking confirmed: {} | TxnId: {}", booking.getBookingReference(), transactionId);

        List<Seat> seats = seatRepository.findAllById(booking.getSeatIds());
        return mapToResponse(booking, seats, booking.getShow());
    }

    // ==========================================
    // STEP 3: Cancel Booking
    // ==========================================

    @Transactional
    public void cancelBooking(String bookingReference, Jwt jwt) {
        Booking booking = bookingRepository.findByBookingReference(bookingReference)
                .orElseThrow(() -> new BookingNotFoundException(bookingReference));

        if (!booking.getUserId().equals(jwt.getSubject())) {
            throw new AccessDeniedException("You do not own this booking.");
        }

        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new IllegalStateException("Booking is already cancelled.");
        }

        booking.setStatus(BookingStatus.CANCELLED);
        bookingRepository.save(booking);

        // Release locks if still pending
        if (booking.getStatus() == BookingStatus.PENDING) {
            seatLockService.releaseSeats(booking.getShow().getId(), booking.getSeatIds());
        }

        log.info("Booking cancelled: {}", bookingReference);
    }

    // ==========================================
    // ASYNC: Send Confirmation Notification
    // ==========================================

    /**
     * Runs in "notificationTaskExecutor" thread pool.
     * Completely non-blocking from the main request thread.
     */
    @Async("notificationTaskExecutor")
    public CompletableFuture<Void> sendBookingConfirmationAsync(Booking booking) {
        try {
            notificationService.sendBookingConfirmation(
                    booking.getUserEmail(),
                    booking.getBookingReference(),
                    booking.getShow().getTitle(),
                    booking.getShow().getShowTime()
            );
            log.debug("Confirmation email sent for booking: {}", booking.getBookingReference());
        } catch (Exception ex) {
            log.error("Failed to send confirmation for booking: {}. Error: {}",
                    booking.getBookingReference(), ex.getMessage());
            // Non-critical - don't rethrow, booking is already confirmed
        }
        return CompletableFuture.completedFuture(null);
    }

    // ==========================================
    // SCHEDULED: Cleanup Expired Bookings
    // ==========================================

    /**
     * Runs every minute.
     * Finds PENDING bookings past their expiry and marks them EXPIRED.
     * Releases any stale Redis locks.
     */
    @Scheduled(fixedRate = 60_000)   // Every 60 seconds
    @Async("bookingTaskExecutor")
    public void cleanupExpiredBookings() {
        List<Booking> expiredBookings = bookingRepository
                .findByStatusAndExpiresAtBefore(BookingStatus.PENDING, LocalDateTime.now());

        if (expiredBookings.isEmpty()) return;

        log.info("Cleaning up {} expired bookings", expiredBookings.size());

        for (Booking booking : expiredBookings) {
            booking.setStatus(BookingStatus.EXPIRED);
            // Ensure Redis locks are released (safety net - TTL should handle this)
            seatLockService.releaseSeats(booking.getShow().getId(), booking.getSeatIds());
        }

        bookingRepository.saveAll(expiredBookings);
    }

    // ==========================================
    // User's Booking History
    // ==========================================

    public List<BookingResponse> getUserBookings(Jwt jwt) {
        String userId = jwt.getSubject();
        List<Booking> bookings = bookingRepository.findByUserIdOrderByCreatedAtDesc(userId);
        return bookings.stream()
                .map(b -> {
                    List<Seat> seats = seatRepository.findAllById(b.getSeatIds());
                    return mapToResponse(b, seats, b.getShow());
                })
                .toList();
    }

    // ==========================================
    // Helpers
    // ==========================================

    private BigDecimal calculateTotal(BigDecimal basePrice, List<Seat> seats) {
        return seats.stream()
                .map(seat -> basePrice.multiply(seat.getPriceMultiplier()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private String generateReference() {
        return "SS-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    private BookingResponse mapToResponse(Booking booking, List<Seat> seats, Show show) {
        List<String> seatLabels = seats.stream()
                .map(s -> s.getRowLabel() + s.getSeatNumber())
                .toList();

        return BookingResponse.builder()
                .bookingId(booking.getId())
                .bookingReference(booking.getBookingReference())
                .showTitle(show.getTitle())
                .showTime(show.getShowTime())
                .venueName(show.getVenue().getName())
                .seatLabels(seatLabels)
                .totalAmount(booking.getTotalAmount())
                .status(booking.getStatus())
                .expiresAt(booking.getExpiresAt())
                .createdAt(booking.getCreatedAt())
                .build();
    }
}
