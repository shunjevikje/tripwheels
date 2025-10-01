package com.tripwheels.dto;

import com.tripwheels.entities.VehicleType;
import lombok.Data;

@Data
public class VehicleCreateRequest {
    private String brand;
    private String model;
    private VehicleType type;
    private Integer seats;
    private String fuelType;
    private String transmission;
    private Double dailyRate;
    private String imageUrl;
}
