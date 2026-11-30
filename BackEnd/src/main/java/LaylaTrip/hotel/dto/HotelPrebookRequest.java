package LaylaTrip.hotel.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record HotelPrebookRequest(

        @NotBlank
        @Size(max = 20000)
        String offerReference

) {
}