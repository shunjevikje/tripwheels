package com.tripwheels.controllers;

import com.tripwheels.dto.UserProfileResponse;
import com.tripwheels.entities.User;
import com.tripwheels.repositories.UserRepository;
import com.tripwheels.services.ReservationService;
import com.tripwheels.util.JwtUtils;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final ReservationService reservationService;
    private final JwtUtils jwtUtils;
    private final UserRepository userRepository;

    @GetMapping({"/profile", "/me/profile"})
    public UserProfileResponse getUserProfile(HttpServletRequest request) {
        String email = jwtUtils.extractUsernameFromRequest(request);
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
        return reservationService.getUserProfile(user.getId());
    }

}
