package com.tripwheels.dto;

import com.tripwheels.entities.Reservation;
import com.tripwheels.entities.Vehicle;
import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class VehicleWithUpcomingDto {
    private Vehicle vehicle;
    private List<Reservation> upcoming;
}
