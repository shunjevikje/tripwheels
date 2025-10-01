package com.tripwheels.dto;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
public class ReservationPreviewResponse {
    private Long vehicleId;
    private String vehicleLabel;
    private Long pickUpLocationId;
    private String pickUpLocationName;
    private Long dropOffLocationId;
    private String dropOffLocationName;

    private LocalDateTime pickUpAt;
    private LocalDateTime dropOffAt;

    private long rentalDays;
    private double dailyRate;
    private double basePrice;
    private String insuranceType;
    private double insuranceFee;
    private double subtotal;
    private double loyaltyDiscount;
    private double totalPrice;

    private boolean available;
    private String currency;

    private String loyaltyTier;
    private double loyaltyPercent;
}
