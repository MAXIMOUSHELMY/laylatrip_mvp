package LaylaTrip.flight.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Instant;
import java.util.List;

public record FlightSearchResponse(

        String providerOfferReference,
        String origin,
        String destination,

        LocalDateTime departureAt,
        LocalDateTime arrivalAt,

        String cabinClass,

        BigDecimal totalPrice,
        String currency,

        int stops,

        Instant expiresAt,

        String tripType,
        LocalDate returnDate,

        int adultsCount,

        List<Integer> minorAges,

        List<Segment> segments

) {

    public record Segment(

            String origin,
            String destination,

            String airlineName,
            String flightNumber,

            LocalDateTime departureAt,
            LocalDateTime arrivalAt,

            int sliceOrder

    ) {
    }
}