package com.tripwheels.services;

import com.tripwheels.dto.ReservationPreviewResponse;
import com.tripwheels.dto.UserProfileResponse;
import com.tripwheels.entities.Location;
import com.tripwheels.entities.Reservation;
import com.tripwheels.entities.User;
import com.tripwheels.entities.Vehicle;
import com.tripwheels.repositories.LocationRepository;
import com.tripwheels.repositories.ReservationRepository;
import com.tripwheels.repositories.UserRepository;
import com.tripwheels.repositories.VehicleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReservationService {

    private final ReservationRepository reservationRepository;
    private final VehicleRepository vehicleRepository;
    private final UserRepository userRepository;
    private final LocationRepository locationRepository;

    @Transactional(readOnly = true)
    public UserProfileResponse getUserProfile(Long userId){
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        List<Reservation> all = reservationRepository.findByUserIdOrderByPickUpAtDesc(userId);

        LocalDateTime now = LocalDateTime.now();
        List<Reservation> upcoming = all.stream()
                .filter(r -> r.getPickUpAt().isAfter(now))
                .sorted((a,b) -> a.getPickUpAt().compareTo(b.getPickUpAt()))
                .toList();

        List<Reservation> past = all.stream()
                .filter(r -> !r.getPickUpAt().isAfter(now))
                .toList();

        long total = all.size();
        LoyaltyInfo li = loyaltyForCount(total);

        return UserProfileResponse.builder()
                .id(user.getId())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .role(user.getRole() != null ? user.getRole().name() : "USER")
                .totalReservations(total)
                .upcomingReservations(upcoming)
                .pastReservations(past)
                .loyaltyTier(li.tier)
                .discountPercent(li.percent)
                .build();
    }

    @Transactional(readOnly = true)
    public List<Reservation> getUserReservations(Long userId) {
        return reservationRepository.findByUserIdOrderByPickUpAtDesc(userId);
    }

    @Transactional
    public void cancelReservation(Long userId, Long reservationId) {
        Reservation r = reservationRepository.findById(reservationId)
                .orElseThrow(() -> new IllegalArgumentException("Reservation not found"));

        if (!r.getUser().getId().equals(userId)) {
            throw new IllegalStateException("You can cancel only your reservations.");
        }

        // If you want to forbid cancel after pickup:
        if (r.getPickUpAt().isBefore(LocalDateTime.now())) {
            throw new IllegalStateException("Cannot cancel after pickup time has passed.");
        }

        reservationRepository.delete(r);
    }

    public ReservationPreviewResponse previewReservation(
            Long userId,
            Long vehicleId,
            Long pickupLocationId,
            Long dropoffLocationId,
            LocalDateTime pickupAt,
            LocalDateTime dropoffAt,
            String insuranceType
    ) {
        if (pickupAt == null || dropoffAt == null || !dropoffAt.isAfter(pickupAt)) {
            throw new IllegalArgumentException("Invalid pickup/dropoff date-time range.");
        }

        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new IllegalArgumentException("Vehicle not found"));

        Location pickupLoc = locationRepository.findById(pickupLocationId)
                .orElseThrow(() -> new IllegalArgumentException("Pickup location not found"));

        Location dropoffLoc = (dropoffLocationId != null)
                ? locationRepository.findById(dropoffLocationId)
                .orElseThrow(() -> new IllegalArgumentException("Dropoff location not found"))
                : pickupLoc;

        boolean available = !reservationRepository.existsOverlappingReservations(
                vehicleId, pickupAt, dropoffAt
        );

        long hours = Duration.between(pickupAt, dropoffAt).toHours();
        long days = (hours + 23) / 24;
        if (days == 0) days = 1;

        double dailyRate = vehicle.getDailyRate();
        double base = days * dailyRate;
        double insuranceFee = calcInsuranceFee(insuranceType, days);
        double oneWayFee = pickupLoc.getId().equals(dropoffLoc.getId()) ? 0.0 : 30.0;

        double subtotal = base + insuranceFee + oneWayFee;

        long past = reservationRepository.countByUserId(userId);
        LoyaltyInfo li = loyaltyForCount(past);

        double loyaltyDiscount = - (li.percent / 100.0) * subtotal; // negative number
        double total = subtotal + loyaltyDiscount;

        return ReservationPreviewResponse.builder()
                .vehicleId(vehicle.getId())
                .vehicleLabel(vehicle.getBrand() + " " + vehicle.getModel())
                .pickUpLocationId(pickupLoc.getId())
                .pickUpLocationName(pickupLoc.getName())
                .dropOffLocationId(dropoffLoc.getId())
                .dropOffLocationName(dropoffLoc.getName())
                .pickUpAt(pickupAt)
                .dropOffAt(dropoffAt)
                .rentalDays(days)
                .dailyRate(dailyRate)
                .basePrice(base)
                .insuranceType(insuranceType)
                .insuranceFee(insuranceFee)
                .subtotal(subtotal)
                .loyaltyDiscount(loyaltyDiscount)
                .loyaltyTier(li.tier)
                .loyaltyPercent(li.percent)
                .totalPrice(total)
                .available(available)
                .currency("EUR")
                .build();
    }


    @Transactional
    public Reservation  createReservationGuestAware(
            Long vehicleId,
            Long userId,
            String contactEmail,
            Long pickupLocationId,
            Long dropoffLocationId,
            LocalDateTime pickUpAt,
            LocalDateTime dropOffAt,
            String insurance,
            String driverFirstName,
            String driverLastName,
            String passportNumber,
            String driverLicenseNumber,
            LocalDate driverLicenseExpiry,
            String paymentMethod,
            String cardLast4
    ) {
        if (pickUpAt == null || dropOffAt == null || !dropOffAt.isAfter(pickUpAt)) {
            throw new IllegalArgumentException("Invalid pickup/dropoff date-time.");
        }

        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new IllegalArgumentException("Vehicle not found"));

        Location pickupLoc = locationRepository.findById(pickupLocationId)
                .orElseThrow(() -> new IllegalArgumentException("Pickup location not found"));

        Location dropoffLoc = (dropoffLocationId != null)
                ? locationRepository.findById(dropoffLocationId)
                .orElseThrow(() -> new IllegalArgumentException("Dropoff location not found"))
                : pickupLoc;


        User user = null;
        if (userId != null) {
            user = userRepository.findById(userId)
                    .orElseThrow(() -> new IllegalArgumentException("User not found"));
        } else {
            if (contactEmail == null || !contactEmail.contains("@")) {
                throw new IllegalArgumentException("A valid contactEmail is required for guest booking.");
            }
        }

        boolean overlaps = reservationRepository.existsOverlappingReservations(vehicleId, pickUpAt, dropOffAt);
        if (overlaps) throw new IllegalStateException("Vehicle not available for the selected dates.");

        long days = Math.max(1, java.time.Duration.between(pickUpAt, dropOffAt).toDays());
        double base = days * vehicle.getDailyRate();
        double insuranceAdd = switch (insurance == null ? "NONE" : insurance.toUpperCase()) {
            case "BASIC" -> 5.0 * days;
            case "FULL"  -> 10.0 * days;
            default      -> 0.0; // NONE
        };
        double oneWayFee = pickupLoc.getId().equals(dropoffLoc.getId()) ? 0.0 : 30.0;
        double subtotal  = base + insuranceAdd + oneWayFee;

        double loyaltyDiscount = 0.0;
        if (user != null) {
            long past = reservationRepository.countByUserId(user.getId());
            LoyaltyInfo li = loyaltyForCount(past);
            loyaltyDiscount = - (li.percent / 100.0) * subtotal;
        }

        double total = subtotal + loyaltyDiscount;

        String safePayment = (paymentMethod == null) ? "ONSITE" : paymentMethod.toUpperCase();
        String safeLast4 = (cardLast4 == null) ? "" : cardLast4.replaceAll("\\D+", "");
        if (!safeLast4.isEmpty() && safeLast4.length() > 4) {
            safeLast4 = safeLast4.substring(safeLast4.length() - 4);
        }
        if (!safePayment.equals("ONSITE") && !safePayment.equals("CARD")) {
            safePayment = "ONSITE";
            safeLast4 = "";
        }
        if (safePayment.equals("ONSITE")) {
            safeLast4 = "";
        }

        Reservation res = Reservation.builder()
                .vehicle(vehicle)
                .user(user)
                .contactEmail(user == null ? contactEmail : null)
                .pickupLocation(pickupLoc)
                .dropoffLocation(dropoffLoc)
                .pickUpAt(pickUpAt)
                .dropOffAt(dropOffAt)
                .insuranceType(insurance)
                .totalPrice(total)
                .driverFirstName(driverFirstName)
                .driverLastName(driverLastName)
                .passportNumber(passportNumber)
                .driverLicenseNumber(driverLicenseNumber)
                .driverLicenseExpiry(driverLicenseExpiry)
                .paymentMethod(safePayment)
                .cardLast4(safeLast4)
                .build();

        return reservationRepository.save(res);
    }

    @Transactional
    public void cancelReservationAsAdmin(Long reservationId) {
        Reservation r = reservationRepository.findById(reservationId)
                .orElseThrow(() -> new IllegalArgumentException("Reservation not found"));
        reservationRepository.delete(r);
    }


    private double calcInsuranceFee(String insuranceType, long days) {
        String t = (insuranceType == null ? "NONE" : insuranceType.toUpperCase());
        return switch (t) {
            case "BASIC" -> 5.0 * days;
            case "FULL"  -> 10.0 * days;
            default      -> 0.0; // NONE
        };
    }

    private static class LoyaltyInfo {
        final String tier;
        final double percent;

        LoyaltyInfo(String tier, double percent) {
            this.tier = tier;
            this.percent = percent;
        }
    }

    private LoyaltyInfo loyaltyForCount(long past) {
        if (past >= 15) return new LoyaltyInfo("PLATINUM", 20.0);
        if (past >= 10) return new LoyaltyInfo("GOLD", 15.0);
        if (past >= 5)  return new LoyaltyInfo("SILVER", 10.0);
        if (past >= 3)  return new LoyaltyInfo("BRONZE", 5.0);
        return new LoyaltyInfo("NONE", 0.0);
    }

}
