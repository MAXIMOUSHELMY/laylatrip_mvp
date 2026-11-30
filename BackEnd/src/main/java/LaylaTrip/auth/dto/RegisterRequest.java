package LaylaTrip.auth.dto;

import jakarta.validation.constraints.*;
import java.nio.charset.StandardCharsets;

public record RegisterRequest(

        @NotBlank(message = "Full name is required")
        @Size(max = 150)
        String fullName,

        @NotBlank(message = "Email is required")
        @Email(message = "Invalid email format")
        @Size(max = 255)
        String email,

        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 72)
        String password,

        @Size(max = 20)
        String phone

) {

    @AssertTrue(message = "Password must not exceed 72 bytes")
    public boolean isPasswordWithinBcryptLimit() {

        return password == null ||
                password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }
}