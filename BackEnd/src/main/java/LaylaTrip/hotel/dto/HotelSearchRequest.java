package LaylaTrip.hotel.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.List;

public record HotelSearchRequest(

        @NotBlank
        @Size(max = 100)
        String city,

        @NotBlank
        @Pattern(regexp = "[A-Z]{2}")
        String countryCode,

        @NotNull
        @FutureOrPresent
        LocalDate checkIn,

        @NotNull
        @Future
        LocalDate checkOut,

        @NotEmpty
        @Size(max = 5)
        List<@NotNull @Valid Occupancy> occupancies,

        @NotBlank
        @Pattern(regexp = "[A-Z]{3}")
        String currency,

        @NotBlank
        @Pattern(regexp = "[A-Z]{2}")
        String guestNationality,

        @Min(1)
        @Max(50)
        Integer limit

) {

    @AssertTrue(message = "Check-out must be after check-in")
    public boolean isValidStay() {

        return checkIn == null || checkOut == null
                || checkOut.isAfter(checkIn);
    }

    public record Occupancy(

            @Min(1)
            @Max(6)
            int adults,

            @Size(max = 4)
            List<@NotNull @Min(0) @Max(17) Integer> children

    ) {

        public Occupancy {
            if (children == null) {
                children = List.of();
            }
        }
    }
}