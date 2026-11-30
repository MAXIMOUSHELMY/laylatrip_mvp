package LaylaTrip.traveler.dto;

import java.time.LocalDate;

public record TravelerResponse(

        Long id,
        String firstName,
        String lastName,
        LocalDate dateOfBirth,
        String nationality,
        boolean passportSaved,
        LocalDate passportExpiryDate

) {
}