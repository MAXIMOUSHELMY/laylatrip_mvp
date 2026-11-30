package LaylaTrip.flight.service;

import LaylaTrip.flight.dto.FlightSearchResponse;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.List;

@Service
public class FlightPersistenceService {

    private final JdbcTemplate jdbcTemplate;
    private final FlightOfferAccessService accessService;

    public FlightPersistenceService(
            JdbcTemplate jdbcTemplate, FlightOfferAccessService accessService) {

        this.jdbcTemplate = jdbcTemplate;
        this.accessService = accessService;
    }

    @Transactional
    public void saveOffers(
            String providerName,
            List<FlightSearchResponse> offers, Long userId, Instant fetchedAt) {

        if (offers.isEmpty()) {
            return;
        }

        Long providerId = jdbcTemplate.queryForObject(
                """
                SELECT id FROM travel_providers
                WHERE api_identifier = ?
                AND is_active = TRUE
                """,
                Long.class,
                providerName
        );

        for (FlightSearchResponse offer : offers.stream()
                .sorted(Comparator.comparing(
                        FlightSearchResponse::providerOfferReference))
                .toList()) {

            Long originId = findAirportId(offer.origin());

            Long destinationId =
                    findAirportId(offer.destination());

            List<Long> offerIds = jdbcTemplate.query(
                    """
                    INSERT INTO flight_offers (
                        provider_id,
                        origin_airport_id,
                        destination_airport_id,
                        provider_offer_reference,
                        departure_at,
                        arrival_at,
                        cabin_class,
                        total_price,
                        currency,
                        stops,
                        expires_at,
                        fetched_at,
                        trip_type,
                        return_date,
                        adults_count,
                        minor_ages
                    )
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    ON CONFLICT (
                        provider_id,
                        provider_offer_reference
                    )
                    DO UPDATE SET
                        origin_airport_id = EXCLUDED.origin_airport_id,
                        destination_airport_id = EXCLUDED.destination_airport_id,
                        departure_at = EXCLUDED.departure_at,
                        arrival_at = EXCLUDED.arrival_at,
                        cabin_class = EXCLUDED.cabin_class,
                        total_price = EXCLUDED.total_price,
                        currency = EXCLUDED.currency,
                        stops = EXCLUDED.stops,
                        expires_at = EXCLUDED.expires_at,
                        fetched_at = EXCLUDED.fetched_at,
                        trip_type = EXCLUDED.trip_type,
                        return_date = EXCLUDED.return_date,
                        adults_count = EXCLUDED.adults_count,
                        minor_ages = EXCLUDED.minor_ages
                    WHERE flight_offers.fetched_at IS NULL
                       OR flight_offers.fetched_at <= EXCLUDED.fetched_at
                    RETURNING id
                    """,
                    (rs, rowNum) -> rs.getLong("id"),

                    providerId,
                    originId,
                    destinationId,
                    offer.providerOfferReference(),
                    offer.departureAt(),
                    offer.arrivalAt(),
                    offer.cabinClass(),
                    offer.totalPrice(),
                    offer.currency(),
                    offer.stops(),

                    LocalDateTime.ofInstant(
                            offer.expiresAt(),
                            ZoneOffset.UTC
                    ),

                    LocalDateTime.ofInstant(fetchedAt, ZoneOffset.UTC),

                    offer.tripType(),
                    offer.returnDate(),
                    offer.adultsCount(),
                    offer.minorAges().toString()
            );

            if (offerIds.isEmpty()) {
                continue;
            }

            jdbcTemplate.update("DELETE FROM flight_segments WHERE flight_offer_id = ?",
                    offerIds.getFirst());
            saveSegments(
                    offerIds.getFirst(),
                    offer.segments()
            );
        }
        accessService.grantAccess(userId, providerName, offers);
    }

    private void saveSegments(
            Long offerId,
            List<FlightSearchResponse.Segment> segments) {

        int order = 1;

        for (FlightSearchResponse.Segment segment : segments) {

            jdbcTemplate.update(
                    """
                    INSERT INTO flight_segments (
                        flight_offer_id,
                        departure_airport_id,
                        arrival_airport_id,
                        airline_name,
                        flight_number,
                        departure_at,
                        arrival_at,
                        segment_order,
                        slice_order
                    )
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """,

                    offerId,
                    findAirportId(segment.origin()),
                    findAirportId(segment.destination()),
                    segment.airlineName(),
                    segment.flightNumber(),
                    segment.departureAt(),
                    segment.arrivalAt(),
                    order++,
                    segment.sliceOrder()
            );
        }
    }

    private Long findAirportId(String iataCode) {

        return jdbcTemplate.queryForObject(
                """
                SELECT id FROM airports
                WHERE iata_code = ?
                """,
                Long.class,
                iataCode
        );
    }
}
