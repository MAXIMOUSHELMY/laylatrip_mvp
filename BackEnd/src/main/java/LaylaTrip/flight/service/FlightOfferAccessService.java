package LaylaTrip.flight.service;

import LaylaTrip.flight.dto.FlightSearchResponse;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class FlightOfferAccessService {

    private final JdbcTemplate jdbcTemplate;

    public FlightOfferAccessService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional
    public void grantAccess(
            Long userId,
            String providerName,
            List<FlightSearchResponse> offers) {

        if (offers.isEmpty()) {
            return;
        }

        List<Object[]> parameters = offers.stream()
                .map(offer -> new Object[]{
                        userId,
                        providerName,
                        offer.providerOfferReference()
                })
                .toList();

        jdbcTemplate.batchUpdate(
                """
                INSERT INTO flight_offer_users (
                    flight_offer_id,
                    user_id
                )

                SELECT f.id, ?
                FROM flight_offers f

                JOIN travel_providers p
                    ON p.id = f.provider_id

                WHERE p.api_identifier = ?
                AND f.provider_offer_reference = ?
                AND p.is_active = TRUE

                ON CONFLICT DO NOTHING
                """,
                parameters
        );
    }
}