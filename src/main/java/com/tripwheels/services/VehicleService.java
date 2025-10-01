package com.tripwheels.services;

import com.tripwheels.entities.Vehicle;
import com.tripwheels.entities.VehicleType;
import com.tripwheels.repositories.ReservationRepository;
import com.tripwheels.repositories.VehicleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class VehicleService {

    private final VehicleRepository vehicleRepository;
    private final ReservationRepository reservationRepository;

    public List<Vehicle> getAllVehicles() {
        return vehicleRepository.findAll();
    }

    public List<Vehicle> searchVehicles(
            LocalDateTime pickupAt,
            LocalDateTime dropoffAt,
            VehicleType type,
            Long pickupLocationId,
            Long dropoffLocationId,
            Integer seats
    ) {
        // 1. Base pool by type (and seats if provided)
        List<Vehicle> candidates = (seats != null && seats > 0)
                ? vehicleRepository.findByTypeAndSeatsGreaterThanEqual(type, seats)
                : vehicleRepository.findByType(type);

        // 2. Filter by availability
        List<Vehicle> available = candidates.stream()
                .filter(v -> reservationRepository
                        .findOverlapping(v.getId(), pickupAt, dropoffAt)
                        .isEmpty())
                .toList();

        long totalByType = vehicleRepository.countByType(type);
        long reservedByType = reservationRepository.countActiveByTypeAndPeriod(type, pickupAt, dropoffAt);
        double utilization = (totalByType > 0) ? (reservedByType * 1.0 / totalByType) : 0.0;

        double multiplier = 1.0;
        if (utilization >= 0.95) {
            multiplier = 1.30;
        } else if (utilization >= 0.90) {
            multiplier = 1.20;
        } else if (utilization >= 0.80) {
            multiplier = 1.10;
        } else if (utilization >= 0.70) {
            multiplier = 1.05;
        }

        List<Vehicle> adjusted = new ArrayList<>(available.size());
        for (Vehicle v : available) {
            Vehicle copy = Vehicle.builder()
                    .id(v.getId())
                    .brand(v.getBrand())
                    .model(v.getModel())
                    .type(v.getType())
                    .seats(v.getSeats())
                    .fuelType(v.getFuelType())
                    .transmission(v.getTransmission())
                    .dailyRate(round2(v.getDailyRate() * multiplier)) // <-- dynamic pricing here
                    .available(v.isAvailable())
                    .imageUrl(v.getImageUrl())
                    .currentLocation(v.getCurrentLocation())
                    .build();

            adjusted.add(copy);
        }

        return adjusted;
    }

    public Vehicle addVehicle(Vehicle vehicle){
        return vehicleRepository.save(vehicle);
    }

    public Vehicle updateVehicle(Long id, Vehicle updated) {
        Vehicle vehicle = vehicleRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Vehicle not found"));

        vehicle.setBrand(updated.getBrand());
        vehicle.setModel(updated.getModel());
        vehicle.setType(updated.getType());
        vehicle.setSeats(updated.getSeats());
        vehicle.setFuelType(updated.getFuelType());
        vehicle.setTransmission(updated.getTransmission());
        vehicle.setDailyRate(updated.getDailyRate());
        vehicle.setAvailable(updated.isAvailable());

        return vehicleRepository.save(vehicle);
    }

    public void deleteVehicle(Long id){
        vehicleRepository.deleteById(id);
    }

    private static double round2(double val) {
        return Math.round(val * 100.0) / 100.0;
    }
}
