package com.tripwheels.dto;

import com.tripwheels.entities.Reservation;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
@AllArgsConstructor
public class UserProfileResponse {
    private Long id;
    private String fullName;
    private String email;
    private String role;

    private long totalReservations;
    private List<Reservation> pastReservations;
    private List<Reservation> upcomingReservations;

    private String loyaltyTier;
    private double discountPercent;

}
