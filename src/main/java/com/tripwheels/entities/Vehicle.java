package com.tripwheels.entities;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name="vehicles")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Vehicle {


    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String brand;
    private String model;
    @Enumerated(EnumType.STRING)
    private VehicleType type;
    private int seats;
    private String fuelType;
    private String transmission;
    private double dailyRate;
    private boolean available;
    private String imageUrl;

    @ManyToOne
    @JoinColumn(name = "current_location_id")
    private Location currentLocation;
}
