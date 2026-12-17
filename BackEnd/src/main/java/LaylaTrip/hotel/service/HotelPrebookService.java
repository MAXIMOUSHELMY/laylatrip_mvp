package LaylaTrip.hotel.service;

import tools.jackson.databind.JsonNode;
import LaylaTrip.provider.ProviderMoney;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import LaylaTrip.config.SupplierTransport;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.UUID;

@Service
public class HotelPrebookService {

    private final JdbcTemplate jdbcTemplate;
    private final RestClient client;
    private final String apiKey;
    private final TransactionTemplate transactions;
    private final HotelPrebookAttempts attempts;

    public HotelPrebookService(
            JdbcTemplate jdbcTemplate, TransactionTemplate transactions,
            HotelPrebookAttempts attempts,
            @Value("${app.liteapi.booking-base-url}") String baseUrl,
            @Value("${app.liteapi.api-key}") String apiKey,
            @Value("${app.liteapi.prebook-read-timeout-ms:60000}") int readTimeoutMs) {

        this.jdbcTemplate = jdbcTemplate;
        this.transactions = transactions;
        this.attempts = attempts;
        this.apiKey = apiKey;

        var factory = SupplierTransport.factory(readTimeoutMs);


        this.client = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .build();
    }

    public String reconcile(String reference, long userId) {
        return attempts.reconcile(userId, reference);
    }

    public Map<String, Object> prebook(
            String reference,
            Long userId) {

        var offers = jdbcTemplate.query(
                """
                SELECT ho.id,
                       ho.provider_id,
                       ho.total_price,
                       ho.currency,
                       ho.expires_at

                FROM hotel_offers ho

                JOIN travel_providers p
                    ON p.id = ho.provider_id

                WHERE md5(ho.provider_offer_reference) = md5(?)
                AND ho.provider_offer_reference = ?
                AND ho.user_id = ?
                AND p.api_identifier = 'LITEAPI'
                AND p.is_active = TRUE

                ORDER BY ho.fetched_at DESC, ho.id DESC

                LIMIT 1
                """,

                (rs, rowNum) -> new SavedOffer(
                        rs.getLong("id"),
                        rs.getLong("provider_id"),
                        rs.getBigDecimal("total_price"),
                        rs.getString("currency").trim(),
                        rs.getObject("expires_at",
                                LocalDateTime.class)
                ),

                reference, reference,
                userId
        );

        if (offers.isEmpty()) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Hotel offer not found");
        }

        var oldOffer = offers.getFirst();

        LocalDateTime now =
                LocalDateTime.now(ZoneOffset.UTC);

        var key = new HotelPrebookAttempts.Key(userId, oldOffer.providerId(), reference);
        var previous = attempts.replay(key, now);
        if (previous.isPresent()) {
            return previous.get();
        }
        if (oldOffer.expiresAt() == null ||
                !oldOffer.expiresAt().isAfter(now)) {

            throw new ResponseStatusException(
                    HttpStatus.GONE,
                    "Hotel offer expired");
        }

        if (!apiKey.startsWith("sand_")) {

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Sandbox API key required");
        }

        if (!attempts.reserve(key)) {
            return attempts.replay(key, LocalDateTime.now(ZoneOffset.UTC)).orElseThrow();
        }
        Map<String, Object> result;
        try {
            result = executePrebook(reference, oldOffer, now, key);
        } catch (RuntimeException failure) {
            try {
                String status = failure instanceof ResponseStatusException ex &&
                        ex.getStatusCode() == HttpStatus.GONE ? "UNAVAILABLE" : "UNKNOWN";
                attempts.finish(key, status, null);
            } catch (RuntimeException stateFailure) {
                failure.addSuppressed(stateFailure);
            }
            throw failure;
        }
        if (!((Instant) result.get("expiresAt")).isAfter(Instant.now())) {
            throw new ResponseStatusException(HttpStatus.GONE, "Prebook session expired");
        }
        return result;
    }

    private Map<String, Object> executePrebook(String reference, SavedOffer oldOffer,
            LocalDateTime now, HotelPrebookAttempts.Key key) {
        JsonNode response;

        try {

            response = client.post()
                    .uri("/v3.0/rates/prebook")
                    .header("X-API-Key", apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of(
                            "offerId", reference,
                            "usePaymentSdk", false
                    ))
                    .retrieve()
                    .body(JsonNode.class);

        } catch (RestClientResponseException ex) {

            if (ex.getStatusCode().value() == 404 ||
                ex.getStatusCode().value() == 410) {

                throw new ResponseStatusException(
                        HttpStatus.GONE,
                        "Hotel offer unavailable");
            }

            System.err.println("LiteAPI prebook failed: HTTP " + ex.getStatusCode().value() + " " + ex.getResponseBodyAsString());
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "LiteAPI prebook failed");

        } catch (RestClientException ex) {

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Hotel provider unavailable");
        }

        if (response == null ||
                !response.path("data").isObject()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Invalid prebook response");
        }

        JsonNode data = response.path("data");

        String prebookId =
                data.path("prebookId").asText("");

        String currency =
                data.path("currency").asText("");

        BigDecimal currentPrice;

        try {

            currentPrice = new BigDecimal(
                    data.path("price").asText());

        } catch (NumberFormatException ex) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Invalid hotel price");
        }

        if (prebookId.isBlank() ||
                !currency.equals(oldOffer.currency()) ||
                !ProviderMoney.fitsOfferStorage(currentPrice, currency)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Invalid prebook information");
        }

        boolean priceChanged =
                oldOffer.price().compareTo(currentPrice) != 0;

        String status = priceChanged
                ? "PRICE_CHANGED"
                : "VERIFIED";

        UUID sessionId = UUID.randomUUID();

        // The deadline limits local replay and is not a supplier availability guarantee.
        LocalDateTime replayDeadline = now.plusMinutes(5);
        LocalDateTime expiresAt = oldOffer.expiresAt().isBefore(replayDeadline)
                ? oldOffer.expiresAt() : replayDeadline;

        var roomPolicies = new java.util.ArrayList<JsonNode>();
        boolean completePolicies = data.path("roomTypes").isArray() && !data.path("roomTypes").isEmpty();
        for (JsonNode room : data.path("roomTypes")) {
            if (!room.path("rates").isArray() || room.path("rates").isEmpty()) completePolicies=false;
            for (JsonNode rate : room.path("rates")) {
                JsonNode policy=rate.path("cancellationPolicies");
                if (!policy.isObject() || policy.isEmpty()) completePolicies=false;
                roomPolicies.add(policy);
            }
        }
        String terms = completePolicies && !roomPolicies.isEmpty()
                ? tools.jackson.databind.json.JsonMapper.shared().writeValueAsString(Map.of(
                        "roomPolicies",roomPolicies,"termsAndConditions",data.path("termsAndConditions").asText(""))) : null;
        String persistedTerms=terms!=null && terms.length()<=12000 ? terms : null;
        transactions.executeWithoutResult(transaction -> {
            jdbcTemplate.update("""
                    INSERT INTO hotel_prebook_sessions (
                        id, hotel_offer_id, provider_prebook_reference, old_price, current_price,
                        currency, status, created_at, expires_at, supplier_terms
                    )
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, CAST(? AS jsonb))
                    """, sessionId, oldOffer.id(), prebookId, oldOffer.price(), currentPrice,
                    currency, status, now, expiresAt, persistedTerms);
            attempts.finish(key, "COMPLETED", sessionId);
        });

        return HotelPrebookAttempts.response(sessionId, status, oldOffer.price(), currentPrice,
                currency, expiresAt);
    }

    private record SavedOffer(
            Long id,
            Long providerId,
            BigDecimal price,
            String currency,
            LocalDateTime expiresAt
    ) {
    }
}