package LaylaTrip.traveler.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

public record TravelerRequest(

        @NotBlank
        @Size(max = 100)
        String firstName,

        @NotBlank
        @Size(max = 100)
        String lastName,

        @NotNull
        @PastOrPresent
        LocalDate dateOfBirth,

        @NotBlank
        @Pattern(regexp = "[A-Z]{2}")
        String nationality,

        @Size(max = 20)
        String passportNumber,

        @Future
        LocalDate passportExpiryDate

) {

    @Override
    public String toString() {
        return "TravelerRequest[redacted]";
    }

    @AssertTrue(message = "Passport number and expiry date must be provided together")
    public boolean isPassportValid() {

        boolean hasNumber = passportNumber != null
                && !passportNumber.isBlank();

        return hasNumber == (passportExpiryDate != null);
    }
}