package LaylaTrip.hotel.service;

import LaylaTrip.hotel.dto.HotelSearchResponse;
import LaylaTrip.hotel.dto.HotelSearchRequest;
import tools.jackson.databind.ObjectMapper;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class HotelPersistenceService {

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper json;

    public HotelPersistenceService(JdbcTemplate jdbcTemplate, ObjectMapper json) {
        this.jdbcTemplate = jdbcTemplate;
        this.json = json;
    }

    @Transactional
    public void saveOffers(
            String providerName,
            List<HotelSearchResponse> offers,
            Long userId, List<HotelSearchRequest.Occupancy> occupancies) {

        if (offers.isEmpty()) {
            return;
        }

        var providers = jdbcTemplate.queryForList(
                """
                SELECT id FROM travel_providers
                WHERE api_identifier = ?
                AND is_active = TRUE
                """,
                Long.class,
                providerName
        );

        if (providers.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Hotel provider is not registered");
        }

        Long providerId = providers.getFirst();

        LocalDateTime fetchedAt =
                LocalDateTime.now(ZoneOffset.UTC);

        LocalDateTime expiresAt =
                fetchedAt.plusMinutes(10);

        for (HotelSearchResponse offer : offers) {

            Long cityId = saveCity(
                    offer.city(),
                    offer.countryCode()
            );

            Long hotelId = saveHotel(providerId, cityId, offer);

            String roomDescription = offer.rooms()
                    .stream()
                    .map(HotelSearchResponse.RoomRate::roomName)
                    .collect(Collectors.joining(" | "));

            String cancellationPolicy = offer.rooms()
                    .stream()
                    .map(HotelSearchResponse.RoomRate::cancellationPolicy)
                    .filter(Objects::nonNull)
                    .collect(Collectors.joining("\n"));

            jdbcTemplate.update(
                    """
                    INSERT INTO hotel_offers (
                        hotel_id,
                        provider_id,
                        provider_offer_reference,
                        check_in,
                        check_out,
                        rooms_count,
                        guests_count,
                        room_description,
                        total_price,
                        currency,
                        cancellation_policy,
                        expires_at,
                        fetched_at,
                        user_id, occupancy_snapshot
                    )
                    VALUES (?, ?, ?, ?, ?, ?, ?,
                            LEFT(?, 500), ?, ?, ?, ?, ?, ?, CAST(? AS jsonb))
                    """,

                    hotelId,
                    providerId,
                    offer.providerOfferReference(),

                    offer.checkIn(),
                    offer.checkOut(),

                    offer.roomsCount(),
                    offer.guestsCount(),

                    roomDescription,
                    offer.totalPrice(),
                    offer.currency(),

                    cancellationPolicy,

                    expiresAt,
                    fetchedAt,
                    userId,
                    json.writeValueAsString(occupancies)
            );
        }
    }

    private Long saveCity(String city, String countryCode) {

        return jdbcTemplate.queryForObject(
                """
                INSERT INTO cities (name, country_code)
                VALUES (?, ?)

                ON CONFLICT (name, country_code)
                DO UPDATE SET name = EXCLUDED.name

                RETURNING id
                """,

                Long.class,
                city.trim(),
                countryCode
        );
    }

    private Long saveHotel(
            Long providerId,
            Long cityId,
            HotelSearchResponse offer) {

        BigDecimal rating = offer.starRating();

        if (rating != null &&
                (rating.signum() < 0 ||
                 rating.compareTo(BigDecimal.valueOf(5)) > 0)) {

            rating = null;
        }

        return jdbcTemplate.queryForObject(
                """
                INSERT INTO hotels (
                    provider_id,
                    city_id,
                    name,
                    address,
                    rating,
                    provider_hotel_reference
                )
                VALUES (?, ?, LEFT(?, 200), LEFT(?, 500), ?, ?)

                ON CONFLICT (provider_id, city_id, provider_hotel_reference)
                DO UPDATE SET
                    name = EXCLUDED.name,
                    address = EXCLUDED.address,
                    rating = EXCLUDED.rating

                RETURNING id
                """,

                Long.class,

                providerId,
                cityId,
                offer.hotelName(),
                offer.address(),
                rating,
                offer.providerHotelReference()
        );
    }
}