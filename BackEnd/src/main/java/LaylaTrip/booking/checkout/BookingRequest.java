package LaylaTrip.booking.checkout;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record BookingRequest(
        @Size(max = 20000) String offerReference,
        UUID prebookSessionId,
        @NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal approvedAmount,
        @NotBlank @Pattern(regexp = "[A-Z]{3}") String approvedCurrency,
        @NotEmpty @Size(max = 30) List<@Valid @NotNull Guest> travelers) {
    public record Guest(
            @Positive long travelerId,
            @Min(1) @Max(5) Integer room,
            @Pattern(regexp = "mr|ms|mrs|miss|dr") String title,
            @Pattern(regexp = "m|f") String gender,
            @Pattern(regexp = "\\+[1-9][0-9]{6,14}") String phone) {}
}
