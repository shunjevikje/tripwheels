package com.tripwheels.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class BookingRequest {
    Long vehicleId;
    Long pickupLocationId;
    Long dropoffLocationId;
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm[:ss]")
    LocalDateTime pickUpAt;
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm[:ss]")
    LocalDateTime dropOffAt;
    String insurance;
    String contactEmail;

    String driverFirstName;
    String driverLastName;
    String passportNumber;
    String driverLicenseNumber;

    @JsonFormat(pattern = "yyyy-MM-dd")
    LocalDate driverLicenseExpiry;

    String paymentMethod;
    String cardLast4;
}
