package com.tripwheels.controllers;

import com.tripwheels.dto.BookingRequest;
import com.tripwheels.dto.ReservationPreviewResponse;
import com.tripwheels.entities.Reservation;
import com.tripwheels.entities.User;
import com.tripwheels.repositories.UserRepository;
import com.tripwheels.services.ReservationService;
import com.tripwheels.util.JwtUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/reservations")
@RequiredArgsConstructor
public class ReservationController {

    private final ReservationService reservationService;
    private final JwtUtils jwtUtils;
    private final UserRepository userRepository;

    @PostMapping("/book")
    public ResponseEntity<?> bookVehicle(@RequestBody BookingRequest req, HttpServletRequest request) {
        Long userId = null;
        String email = jwtUtils.extractUsernameFromRequest(request);
        if (email != null) {
            userId = userRepository.findByEmail(email)
                    .orElseThrow(() -> new RuntimeException("User not found"))
                    .getId();
        }

        if (userId == null) {
            String ce = req.getContactEmail();
            if (ce == null || !ce.contains("@")) {
                return ResponseEntity.badRequest().body("contactEmail is required for guest booking");
            }
        }

        Reservation r = reservationService.createReservationGuestAware(
                req.getVehicleId(),
                userId,
                req.getContactEmail(),
                req.getPickupLocationId(),
                req.getDropoffLocationId(),
                req.getPickUpAt(),
                req.getDropOffAt(),
                req.getInsurance(),
                req.getDriverFirstName(),
                req.getDriverLastName(),
                req.getPassportNumber(),
                req.getDriverLicenseNumber(),
                req.getDriverLicenseExpiry(),
                req.getPaymentMethod(),
                req.getCardLast4()
        );
        return ResponseEntity.ok(r);
    }

    @GetMapping("/user")
    public List<Reservation> getUserReservations(HttpServletRequest request) {
        String email = jwtUtils.extractUsernameFromRequest(request);
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
        return reservationService.getUserReservations(user.getId());
    }

    @GetMapping("/preview")
    public ReservationPreviewResponse previewReservation(
            @RequestParam Long vehicleId,
            @RequestParam Long pickupLocationId,
            @RequestParam(required = false) Long dropoffLocationId,
            @RequestParam String pickupAt,
            @RequestParam String dropoffAt,
            @RequestParam(defaultValue = "BASIC") String insuranceType,
            HttpServletRequest request
    ) {
        String email = jwtUtils.extractUsernameFromRequest(request);
        Long userId = null;
        if (email != null) {
            userId = userRepository.findByEmail(email)
                    .orElseThrow(() -> new RuntimeException("User not found"))
                    .getId();
        }

        LocalDateTime pAt = LocalDateTime.parse(pickupAt);
        LocalDateTime dAt = LocalDateTime.parse(dropoffAt);

        return reservationService.previewReservation(
                userId,
                vehicleId,
                pickupLocationId,
                dropoffLocationId,
                pAt,
                dAt,
                insuranceType
        );
    }

    @DeleteMapping("/{reservationId}")
    public ResponseEntity<?> cancelReservation(
            @PathVariable Long reservationId,
            HttpServletRequest request
    ) {
        String email = jwtUtils.extractUsernameFromRequest(request);
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        reservationService.cancelReservation(user.getId(), reservationId);
        return ResponseEntity.ok("Reservation cancelled successfully.");
    }
}
