package com.showsphere.model.dto;

import com.showsphere.model.enums.BookingStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class BookingResponse {
    private Long bookingId;
    private String bookingReference;
    private String showTitle;
    private LocalDateTime showTime;
    private String venueName;
    private List<String> seatLabels;     // e.g., ["A1", "A2"]
    private BigDecimal totalAmount;
    private BookingStatus status;
    private LocalDateTime expiresAt;     // for PENDING bookings
    private LocalDateTime createdAt;
}
