package com.laylatrip.user;
import java.time.Instant;
import java.util.UUID;
public record UserResponse(UUID id, String firstName, String lastName, String email, Instant createdAt) {
    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getFirstName(), user.getLastName(), user.getEmail(), user.getCreatedAt());
    }
}
