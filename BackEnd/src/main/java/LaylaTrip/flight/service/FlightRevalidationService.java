package LaylaTrip.flight.service;

import tools.jackson.databind.JsonNode;
import LaylaTrip.provider.ProviderMoney;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import LaylaTrip.config.SupplierTransport;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Map;

@Service
public class FlightRevalidationService {

    private final JdbcTemplate jdbcTemplate;
    private final RestClient client;
    private final String token;

    public FlightRevalidationService(
            JdbcTemplate jdbcTemplate,
            @Value("${app.duffel.base-url}") String baseUrl,
            @Value("${app.duffel.token}") String token) {

        this.jdbcTemplate = jdbcTemplate;
        this.token = token;

        var factory = SupplierTransport.factory(60000);


        this.client = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .defaultHeader("Duffel-Version", "v2")
                .build();
    }

    public Map<String, Object> revalidate(
            String reference,
            Long userId) {

        if (!reference.matches("off_[A-Za-z0-9]+")) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid offer reference");
        }

        var offers = jdbcTemplate.query(
                """
                SELECT f.total_price,
                       f.currency,
                       f.expires_at

                FROM flight_offers f

                JOIN travel_providers p
                    ON p.id = f.provider_id

                JOIN flight_offer_users fou
                    ON fou.flight_offer_id = f.id

                WHERE f.provider_offer_reference = ?
                AND fou.user_id = ?
                AND p.api_identifier = 'DUFFEL'
                AND p.is_active = TRUE
                """,

                (rs, rowNum) -> new SavedOffer(
                        rs.getBigDecimal("total_price"),
                        rs.getString("currency").trim(),
                        rs.getObject("expires_at",
                                LocalDateTime.class)
                ),

                reference,
                userId
        );

        if (offers.isEmpty()) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Flight offer not found");
        }

        var oldOffer = offers.getFirst();

        if (oldOffer.expiresAt() == null ||
                !oldOffer.expiresAt()
                        .toInstant(ZoneOffset.UTC)
                        .isAfter(Instant.now())) {

            throw new ResponseStatusException(
                    HttpStatus.GONE,
                    "Flight offer expired");
        }

        if (!token.startsWith("duffel_test_")) {

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Duffel is not configured");
        }

        JsonNode response;

        try {

            response = client.get()
                    .uri("/air/offers/{id}", reference)
                    .headers(h -> h.setBearerAuth(token))
                    .retrieve()
                    .body(JsonNode.class);

        } catch (RestClientResponseException ex) {

            if (ex.getStatusCode().value() == 404 ||
                    ex.getStatusCode().value() == 410) {

                throw new ResponseStatusException(
                        HttpStatus.GONE,
                        "Offer no longer available");
            }

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Duffel could not verify the offer");

        } catch (RestClientException ex) {

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Flight provider unavailable");
        }

        if (response == null ||
                !response.path("data").isObject()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Invalid provider response");
        }

        JsonNode offer = response.path("data");

        BigDecimal newPrice;
        Instant expiresAt;

        String currency =
                offer.path("total_currency").asText("");

        try {

            newPrice = new BigDecimal(
                    offer.path("total_amount").asText());

            expiresAt = Instant.parse(
                    offer.path("expires_at").asText());

        } catch (RuntimeException ex) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Invalid offer price or expiry");
        }

        if (!ProviderMoney.fitsOfferStorage(newPrice, currency) ||
                !reference.equals(offer.path("id").asText())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Invalid offer information");
        }

        if (!expiresAt.isAfter(Instant.now())) {

            throw new ResponseStatusException(
                    HttpStatus.GONE,
                    "Flight offer expired");
        }

        boolean priceChanged =
                oldOffer.price().compareTo(newPrice) != 0 ||
                !oldOffer.currency().equals(currency);

        return Map.of(
                "offerReference", reference,
                "status", priceChanged
                        ? "PRICE_CHANGED" : "VERIFIED",
                "oldPrice", oldOffer.price(),
                "oldCurrency", oldOffer.currency(),
                "currentPrice", newPrice,
                "currency", currency,
                "priceChanged", priceChanged,
                "expiresAt", expiresAt
        );
    }

    private record SavedOffer(
            BigDecimal price,
            String currency,
            LocalDateTime expiresAt
    ) {
    }
}