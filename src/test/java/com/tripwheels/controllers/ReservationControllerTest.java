package com.tripwheels.controllers;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tripwheels.config.JwtAuthFilter;
import com.tripwheels.dto.BookingRequest;
import com.tripwheels.dto.ReservationPreviewResponse;
import com.tripwheels.entities.Location;
import com.tripwheels.entities.Reservation;
import com.tripwheels.entities.User;
import com.tripwheels.entities.Vehicle;
import com.tripwheels.repositories.UserRepository;
import com.tripwheels.services.ReservationService;
import com.tripwheels.util.JwtUtils;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;

import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = ReservationController.class)
@AutoConfigureMockMvc(addFilters = false)
class ReservationControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper om;

    // Controller dependencies
    @MockitoBean private ReservationService reservationService;
    @MockitoBean private JwtUtils jwtUtils;
    @MockitoBean private UserRepository userRepository;

    @MockitoBean private JwtAuthFilter jwtAuthFilter;

    @Test
    void verifyBookVehicleIsSuccessfulForGuestUserTest() throws Exception {
        // no auth
        Mockito.when(jwtUtils.extractUsernameFromRequest(any(HttpServletRequest.class)))
                .thenReturn(null);

        Reservation r = Reservation.builder()
                .id(123L)
                .totalPrice(199.99)
                .insuranceType("BASIC")
                .vehicle(Vehicle.builder().id(2L).brand("VW").model("Polo").dailyRate(40.0).build())
                .pickupLocation(Location.builder().id(1L).name("HQ").build())
                .dropoffLocation(Location.builder().id(1L).name("HQ").build())
                .pickUpAt(LocalDateTime.of(2025, 10, 1, 10, 0))
                .dropOffAt(LocalDateTime.of(2025, 10, 5, 10, 0))
                .build();

        Mockito.when(reservationService.createReservationGuestAware(
                eq(2L),
                isNull(),
                eq("guest@example.com"),
                eq(1L),
                eq(1L),
                any(LocalDateTime.class),
                any(LocalDateTime.class),
                eq("BASIC"),
                isNull(), isNull(), isNull(), isNull(), isNull(),
                isNull(),
                isNull()
        )).thenReturn(r);

        BookingRequest req = new BookingRequest();
        req.setVehicleId(2L);
        req.setPickupLocationId(1L);
        req.setDropoffLocationId(1L);
        req.setPickUpAt(LocalDateTime.of(2025, 10, 1, 10, 0));
        req.setDropOffAt(LocalDateTime.of(2025, 10, 5, 10, 0));
        req.setInsurance("BASIC");
        req.setContactEmail("guest@example.com");

        mockMvc.perform(post("/api/reservations/book")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(om.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(123))
                .andExpect(jsonPath("$.totalPrice").value(199.99))
                .andExpect(jsonPath("$.insuranceType").value("BASIC"));
    }

    @Test
    void verifyThatBookingVehicleForGuestUserWithMissingEmailReturnsBadRequestTest() throws Exception {
        Mockito.when(jwtUtils.extractUsernameFromRequest(any(HttpServletRequest.class)))
                .thenReturn(null);

        BookingRequest req = new BookingRequest();
        req.setVehicleId(2L);
        req.setPickupLocationId(1L);
        req.setDropoffLocationId(1L);
        req.setPickUpAt(LocalDateTime.of(2025, 10, 1, 10, 0));
        req.setDropOffAt(LocalDateTime.of(2025, 10, 5, 10, 0));
        req.setInsurance("BASIC");

        mockMvc.perform(post("/api/reservations/book")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(om.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("contactEmail is required for guest booking"));
    }

    @Test
    void verifyPreviewEndpointForLoggedInUserTest() throws Exception {
        Mockito.when(jwtUtils.extractUsernameFromRequest(any(HttpServletRequest.class)))
                .thenReturn("user@example.com");
        Mockito.when(userRepository.findByEmail("user@example.com"))
                .thenReturn(Optional.of(User.builder().id(77L).email("user@example.com").build()));

        ReservationPreviewResponse resp = ReservationPreviewResponse.builder()
                .vehicleId(2L)
                .basePrice(100.0)
                .insuranceFee(10.0)
                .loyaltyDiscount(0.0)
                .totalPrice(110.0)
                .currency("EUR")
                .build();

        Mockito.when(reservationService.previewReservation(
                eq(77L),
                eq(2L),
                eq(1L),
                isNull(),
                any(LocalDateTime.class),
                any(LocalDateTime.class),
                eq("BASIC")
        )).thenReturn(resp);

        mockMvc.perform(get("/api/reservations/preview")
                        .param("vehicleId", "2")
                        .param("pickupLocationId", "1")
                        .param("pickupAt", "2025-10-01T10:00")
                        .param("dropoffAt", "2025-10-05T10:00")
                        .param("insuranceType", "BASIC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vehicleId").value(2))
                .andExpect(jsonPath("$.totalPrice").value(110.0))
                .andExpect(jsonPath("$.currency").value("EUR"));
    }
}
