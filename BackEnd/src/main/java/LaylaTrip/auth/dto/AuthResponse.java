package LaylaTrip.auth.dto;

import java.util.Set;

public record AuthResponse(

        Long id,
        String fullName,
        String email,
        Set<String> roles,
        String token,
        String refreshToken,
        boolean emailVerified

) {
    @Override public String toString() { return "AuthResponse[redacted]"; }
}