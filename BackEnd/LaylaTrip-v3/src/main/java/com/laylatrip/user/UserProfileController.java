package com.laylatrip.user;

import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/**
 * Frontend-aligned alias for /api/v1/user/profile (GET/PUT).
 */
@RestController
@RequestMapping("/api/v1/user")
public class UserProfileController {

    private final UserRepository users;

    public UserProfileController(UserRepository users) {
        this.users = users;
    }

    public record ProfileUpdateRequest(String firstName, String lastName, String fullName) {}

    @GetMapping("/profile")
    public UserResponse getProfile(@AuthenticationPrincipal Jwt jwt) {
        return users.findById(UUID.fromString(jwt.getSubject()))
                .map(UserResponse::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    @PutMapping("/profile")
    @Transactional
    public UserResponse updateProfile(@AuthenticationPrincipal Jwt jwt, @RequestBody ProfileUpdateRequest body) {
        String first = body.firstName();
        String last = body.lastName();
        if ((first == null || first.isBlank()) && body.fullName() != null && !body.fullName().isBlank()) {
            String[] parts = body.fullName().trim().split("\\s+", 2);
            first = parts[0];
            last = parts.length > 1 ? parts[1] : parts[0];
        }
        if (first == null || last == null || first.isBlank() || last.isBlank()
                || first.trim().length() > 80 || last.trim().length() > 80) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid name");
        }
        User user = users.findById(UUID.fromString(jwt.getSubject()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        user.rename(first.trim(), last.trim());
        return UserResponse.from(users.save(user));
    }
}
