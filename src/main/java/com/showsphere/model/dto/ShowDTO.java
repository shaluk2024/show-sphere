package com.showsphere.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@Builder
@AllArgsConstructor
public class ShowDTO {
    private Long id;
    private String title;
    private String description;
    private String genre;
    private String language;
    private LocalDateTime showTime;
    private Integer durationMinutes;
    private BigDecimal basePrice;
    private String venueName;
    private String venueCity;
    private String posterUrl;
    private boolean active;
}
