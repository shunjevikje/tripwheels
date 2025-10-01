package com.tripwheels.controllers;

import com.tripwheels.dto.VehicleCreateRequest;
import com.tripwheels.dto.VehicleWithUpcomingDto;
import com.tripwheels.entities.Reservation;
import com.tripwheels.entities.Vehicle;
import com.tripwheels.repositories.ReservationRepository;
import com.tripwheels.repositories.VehicleRepository;
import com.tripwheels.services.ReservationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final VehicleRepository vehicleRepository;
    private final ReservationRepository reservationRepository;
    private final ReservationService reservationService;

    @GetMapping("/vehicles")
    public List<Vehicle> listVehicles() {
        List<Vehicle> all = vehicleRepository.findAll();
        all.sort(Comparator.comparing(Vehicle::getBrand).thenComparing(Vehicle::getModel));
        return all;
    }

    @PostMapping("/vehicles")
    public Vehicle createVehicle(@RequestBody VehicleCreateRequest req) {
        Vehicle v = Vehicle.builder()
                .brand(req.getBrand())
                .model(req.getModel())
                .type(req.getType())
                .seats(req.getSeats())
                .fuelType(req.getFuelType())
                .transmission(req.getTransmission())
                .dailyRate(req.getDailyRate())
                .imageUrl(req.getImageUrl())
                .build();
        return vehicleRepository.save(v);
    }
    @GetMapping("/reservations")
    public List<Reservation> listAdminReservations(
            @RequestParam(defaultValue = "upcoming") String scope
    ) {
        LocalDateTime now = LocalDateTime.now();

        List<Reservation> all = reservationRepository.findAll();

        List<Reservation> filtered = switch (scope.toLowerCase()) {
            case "all" -> all;
            case "past" -> all.stream().filter(r -> r.getDropOffAt().isBefore(now)).toList();
            default -> all.stream().filter(r -> !r.getPickUpAt().isBefore(now)).toList(); // upcoming
        };

        Comparator<Reservation> byPickupAsc = Comparator.comparing(Reservation::getPickUpAt);
        Comparator<Reservation> byDropoffDesc = Comparator.comparing(Reservation::getDropOffAt).reversed();

        filtered = switch (scope.toLowerCase()) {
            case "past" -> filtered.stream().sorted(byDropoffDesc).toList();
            case "all" -> filtered.stream().sorted(byPickupAsc).toList();
            default -> filtered.stream().sorted(byPickupAsc).toList();
        };

        return filtered;
    }

    @GetMapping("/reservations/upcoming")
    public List<VehicleWithUpcomingDto> vehiclesWithUpcoming() {
        LocalDateTime now = LocalDateTime.now();
        List<Vehicle> all = vehicleRepository.findAll();
        all.sort(Comparator.comparing(Vehicle::getBrand).thenComparing(Vehicle::getModel));

        return all.stream()
                .map(v -> VehicleWithUpcomingDto.builder()
                        .vehicle(v)
                        .upcoming(reservationRepository.findUpcomingByVehicle(v.getId(), now))
                        .build())
                .toList();
    }

    @DeleteMapping("/reservations/{reservationId}")
    public ResponseEntity<?> cancelAsAdmin(@PathVariable Long reservationId) {
        reservationService.cancelReservationAsAdmin(reservationId);
        return ResponseEntity.ok("Reservation cancelled.");
    }
}
