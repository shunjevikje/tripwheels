package com.tripwheels.services;

import com.tripwheels.entities.*;
import com.tripwheels.repositories.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class ReservationServiceTest {

    private ReservationRepository reservationRepository;
    private VehicleRepository vehicleRepository;
    private UserRepository userRepository;
    private LocationRepository locationRepository;
    private ReservationService service;

    @BeforeEach
    void setUp() {
        reservationRepository = mock(ReservationRepository.class);
        vehicleRepository = mock(VehicleRepository.class);
        userRepository = mock(UserRepository.class);
        locationRepository = mock(LocationRepository.class);
        service = new ReservationService(reservationRepository, vehicleRepository, userRepository, locationRepository);
    }

    @Test
    void verifyThatGuestBookingRequiresContactEmailTest() {
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(Vehicle.builder().id(1L).dailyRate(50.0).build()));
        when(locationRepository.findById(10L)).thenReturn(Optional.of(Location.builder().id(10L).name("A").build()));
        when(reservationRepository.existsOverlappingReservations(anyLong(), any(), any())).thenReturn(false);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                service.createReservationGuestAware(
                        1L, null, null, 10L, 10L,
                        LocalDateTime.now().plusDays(1), LocalDateTime.now().plusDays(3),
                        "BASIC", "John", "Doe", "P", "DL", LocalDate.now().plusYears(3),
                        "ONSITE", ""
                )
        );
        assertTrue(ex.getMessage().toLowerCase().contains("contactemail"));
    }

    @Test
    void verifyThatLoggedInUserHasAppliedDiscountAccordingToTheLoyaltyLevelTest() {
        var user = User.builder().id(99L).email("u@x.com").fullName("User").build();
        when(userRepository.findById(99L)).thenReturn(Optional.of(user));
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(Vehicle.builder().id(1L).dailyRate(100.0).build()));
        when(locationRepository.findById(10L)).thenReturn(Optional.of(Location.builder().id(10L).name("A").build()));
        when(reservationRepository.existsOverlappingReservations(anyLong(), any(), any())).thenReturn(false);
        when(reservationRepository.countByUserId(99L)).thenReturn(10L); // GOLD/PLAT threshold -> discount applied
        when(reservationRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var res = service.createReservationGuestAware(
                1L, 99L, null, 10L, 10L,
                LocalDateTime.now().plusDays(1), LocalDateTime.now().plusDays(3),
                "NONE", "John", "Doe", "P", "DL", LocalDate.now().plusYears(3),
                "ONSITE", ""
        );

        assertTrue(res.getTotalPrice() < 200.0);
    }

    @Test
    void verifyThatWhenThereIsOverlapInAvailabilityErrorIsThrownTest() {
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(Vehicle.builder().id(1L).dailyRate(50.0).build()));
        when(locationRepository.findById(10L)).thenReturn(Optional.of(Location.builder().id(10L).name("A").build()));
        when(reservationRepository.existsOverlappingReservations(eq(1L), any(), any())).thenReturn(true);

        assertThrows(IllegalStateException.class, () ->
                service.createReservationGuestAware(
                        1L, null, "guest@mail.com", 10L, 10L,
                        LocalDateTime.now().plusDays(1), LocalDateTime.now().plusDays(3),
                        "FULL", "John", "Doe", "P", "DL", LocalDate.now().plusYears(3),
                        "CARD", "1234"
                )
        );
    }

    @Test
    void verifyThatLast4DigitsFromCardAreStoredOnlyWhenCardIsUsedForPaymentTest() {
        var v = Vehicle.builder().id(1L).dailyRate(50.0).build();
        var loc = Location.builder().id(10L).name("A").build();
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(v));
        when(locationRepository.findById(10L)).thenReturn(Optional.of(loc));
        when(reservationRepository.existsOverlappingReservations(anyLong(), any(), any())).thenReturn(false);
        when(reservationRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        // CARD
        var r1 = service.createReservationGuestAware(1L, null, "g@x.com", 10L, 10L,
                LocalDateTime.now().plusDays(1), LocalDateTime.now().plusDays(2),
                "NONE", "A", "B", "P", "DL", LocalDate.now().plusYears(1),
                "CARD", "9876");
        assertEquals("9876", r1.getCardLast4());

        // ONSITE
        var r2 = service.createReservationGuestAware(1L, null, "g@x.com", 10L, 10L,
                LocalDateTime.now().plusDays(1), LocalDateTime.now().plusDays(2),
                "NONE", "A", "B", "P", "DL", LocalDate.now().plusYears(1),
                "ONSITE", "9999");
        assertEquals("", r2.getCardLast4());
    }
}
