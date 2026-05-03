package com.showsphere.model.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class VenueDTO {
    private Long id;
    private String name;
    private String city;
    private String address;
    private Integer totalCapacity;
}
