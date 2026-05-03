package com.showsphere.repository;

import com.showsphere.entity.*;
import com.showsphere.model.enums.BookingStatus;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface BookingRepository extends JpaRepository<Booking, Long> {

    Optional<Booking> findByBookingReference(String bookingReference);

    List<Booking> findByUserIdOrderByCreatedAtDesc(String userId);

    List<Booking> findByStatusAndExpiresAtBefore(BookingStatus status, LocalDateTime now);

    /**
     * Returns seat IDs already confirmed-booked for a show.
     * Used to prevent double-booking at DB level (Redis lock is primary guard).
     */
    @Query("""
        SELECT s FROM Booking b
        JOIN b.seatIds s
        WHERE b.show.id = :showId
          AND b.status = 'CONFIRMED'
          AND s IN :seatIds
        """)
    List<Long> findConfirmedSeatIdsForShow(
            @Param("showId") Long showId,
            @Param("seatIds") List<Long> seatIds);

    /**
     * All confirmed seat IDs for a show (for availability grid).
     */
    @Query("""
        SELECT s FROM Booking b
        JOIN b.seatIds s
        WHERE b.show.id = :showId
          AND b.status = 'CONFIRMED'
        """)
    List<Long> findConfirmedSeatIdsForShow(@Param("showId") Long showId);
}
