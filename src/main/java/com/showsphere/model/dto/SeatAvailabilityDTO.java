package com.showsphere.model.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class SeatAvailabilityDTO {
    private Long seatId;
    private String rowLabel;
    private Integer seatNumber;
    private String category;             // REGULAR, PREMIUM, VIP
    private BigDecimal price;
    private boolean available;           // false if locked or booked
    private boolean locked;              // locked in Redis (another user is selecting)
}