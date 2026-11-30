package LaylaTrip.flight.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

public record FlightSearchRequest(

        @NotBlank
        @Pattern(regexp = "[A-Z]{3}")
        String origin,

        @NotBlank
        @Pattern(regexp = "[A-Z]{3}")
        String destination,

        @NotNull
        @FutureOrPresent
        LocalDate departureDate,

        @FutureOrPresent
        LocalDate returnDate,

        @Min(1)
        @Max(9)
        int adults,

        @Size(max = 8)
        List<@NotNull @Min(0) @Max(17) Integer> minorAges,

        @NotBlank
        @Pattern(regexp = "economy|premium_economy|business|first")
        String cabinClass,

        @Min(0)
        @Max(2)
        Integer maxConnections

) {

    public FlightSearchRequest {
        if (minorAges == null) {
            minorAges = List.of();
        }
    }

    @AssertTrue(message = "Origin and destination must be different")
    public boolean isRouteValid() {
        return origin == null ||
                destination == null ||
                !origin.equals(destination);
    }

    @AssertTrue(message = "Invalid return date")
    public boolean isReturnDateValid() {
        return returnDate == null ||
                departureDate == null ||
                !returnDate.isBefore(departureDate);
    }

    @AssertTrue(message = "Maximum 9 passengers per search")
    public boolean isPassengerCountValid() {
        return adults + minorAges.size() <= 9;
    }

    @AssertTrue(message = "Each infant requires an accompanying adult")
    public boolean isInfantCountValid() {

        long infants = minorAges.stream()
                .filter(Objects::nonNull)
                .filter(age -> age < 2)
                .count();

        return infants <= adults;
    }
}