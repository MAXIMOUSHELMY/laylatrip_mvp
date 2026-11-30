package LaylaTrip.booking.checkout;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;

@Component
final class SandboxBookingProvider {
    enum Kind { FLIGHT, HOTEL }

    private final RestClient flights;
    private final RestClient hotels;
    private final boolean flightEnabled;
    private final boolean hotelEnabled;

    SandboxBookingProvider(@Value("${app.booking.sandbox-enabled:false}") boolean enabled,
            @Value("${app.duffel.token}") String duffelToken,
            @Value("${app.duffel.base-url}") String duffelUrl,
            @Value("${app.liteapi.api-key}") String hotelKey,
            @Value("${app.liteapi.booking-base-url}") String hotelUrl,
            @Value("${app.booking.timeout-ms:35000}") int timeoutMs) {
        flightEnabled = enabled && duffelToken.startsWith("duffel_test_");
        hotelEnabled = enabled && hotelKey.startsWith("sand_");
        var http = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NEVER)
                .connectTimeout(Duration.ofSeconds(5)).build();
        var factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(Duration.ofMillis(timeoutMs));
        flights = RestClient.builder().baseUrl(duffelUrl).requestFactory(factory)
                .defaultHeader("Duffel-Version", "v2")
                .defaultHeaders(headers -> { if (flightEnabled) headers.setBearerAuth(duffelToken); }).build();
        hotels = RestClient.builder().baseUrl(hotelUrl).requestFactory(factory)
                .defaultHeaders(headers -> { if (hotelEnabled) headers.set("X-API-Key", hotelKey); }).build();
    }

    void requireSandbox(Kind kind) {
        if (kind == Kind.FLIGHT ? !flightEnabled : !hotelEnabled) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Sandbox booking unavailable");
        }
    }

    JsonNode flightOffer(String reference) {
        requireSandbox(Kind.FLIGHT);
        try {
            var offer = data(flights.get().uri("/air/offers/{id}", reference).retrieve());
            requireDuffelSandbox(offer);
            if (!reference.equals(offer.path("id").asText()) || offer.path("partial").asBoolean()) {
                throw new IllegalStateException("Unexpected flight offer");
            }
            return offer;
        } catch (RestClientResponseException failure) {
            int code = failure.getStatusCode().value();
            if (code == 404 || code == 410) {
                throw new ResponseStatusException(HttpStatus.GONE, "Flight offer unavailable");
            }
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Could not verify flight offer");
        } catch (RuntimeException failure) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Could not verify flight offer");
        }
    }

    String create(Kind kind, Map<String, Object> payload) {
        requireSandbox(kind);
        try {
            JsonNode response = kind == Kind.FLIGHT
                    ? data(flights.post().uri("/air/orders").body(Map.of("data", payload)).retrieve())
                    : data(hotels.post().uri("/v3.0/rates/book").body(payload).retrieve());
            if (kind == Kind.FLIGHT) requireDuffelSandbox(response);
            if (kind == Kind.HOTEL && response.path("sandbox").isBoolean() && !response.path("sandbox").booleanValue()) {
                throw new IllegalStateException("Unexpected booking mode");
            }
            String reference = response.path(kind == Kind.FLIGHT ? "id" : "bookingId").asText();
            if (!reference.matches("[A-Za-z0-9_-]{1,200}")) throw new IllegalStateException("Invalid booking reference");
            return reference;
        } catch (RestClientResponseException failure) {
            int code = failure.getStatusCode().value();
            if ((kind == Kind.FLIGHT && code == 422) || (kind == Kind.HOTEL && code == 410)) {
                throw new Rejected();
            }
            throw failure;
        }
    }

    String verify(Kind kind, String reference, BigDecimal approved, String currency) {
        JsonNode booking = lookup(kind, reference);
        if (kind == Kind.FLIGHT) {
            JsonNode payment = booking.path("payment_status");
            if (!payment.path("awaiting_payment").isBoolean() || payment.path("awaiting_payment").booleanValue()
                    || payment.path("paid_at").asText("").isBlank()
                    || !currency.equals(booking.path("total_currency").asText())
                    || approved.compareTo(new BigDecimal(booking.path("total_amount").asText())) != 0
                    || !booking.path("cancelled_at").isNull()) return null;
            return boundedReference(booking.path("booking_reference").asText());
        }
        if (!"CONFIRMED".equals(booking.path("status").asText())) return null;
        return boundedReference(booking.path("hotelConfirmationCode")
                .asText(booking.path("hotel_confirmation_code").asText(reference)));
    }

    JsonNode lookup(Kind kind, String reference) {
        requireSandbox(kind);
        var booking = kind == Kind.FLIGHT
                ? data(flights.get().uri("/air/orders/{id}", reference).retrieve())
                : data(hotels.get().uri("/v3.0/bookings/{id}", reference).retrieve());
        if (kind == Kind.FLIGHT) requireDuffelSandbox(booking);
        if (kind == Kind.HOTEL && booking.path("sandbox").isBoolean() && !booking.path("sandbox").booleanValue()) {
            throw new IllegalStateException("Unexpected booking mode");
        }
        if (!reference.equals(booking.path(kind == Kind.FLIGHT ? "id" : "bookingId").asText())) {
            throw new IllegalStateException("Booking reference mismatch");
        }
        return booking;
    }

    JsonNode flightCancellationQuote(String reference) {
        JsonNode order = lookup(Kind.FLIGHT, reference);
        boolean cancellable = false;
        for (JsonNode action : order.path("available_actions")) {
            if ("cancel".equals(action.asText())) cancellable = true;
        }
        if (!cancellable) throw new ResponseStatusException(HttpStatus.CONFLICT, "Order cannot be canceled online");
        var quote = data(flights.post().uri("/air/order_cancellations")
                .body(Map.of("data", Map.of("order_id", reference))).retrieve());
        requireDuffelSandbox(quote);
        if (!reference.equals(quote.path("order_id").asText())) throw new IllegalStateException("Quote mismatch");
        return quote;
    }

    boolean cancel(Kind kind, String reference, String quote) {
        requireSandbox(kind);
        if (kind == Kind.FLIGHT) {
            var result = data(flights.post().uri("/air/order_cancellations/{id}/actions/confirm", quote).retrieve());
            requireDuffelSandbox(result);
            return quote.equals(result.path("id").asText()) && reference.equals(result.path("order_id").asText())
                    && !result.path("confirmed_at").asText("").isBlank();
        }
        var result = data(hotels.put().uri("/v3.0/bookings/{id}", reference).retrieve());
        return reference.equals(result.path("bookingId").asText())
                && java.util.Set.of("CANCELLED", "CANCELLED_WITH_CHARGES").contains(result.path("status").asText());
    }

    private static JsonNode data(RestClient.ResponseSpec response) {
        JsonNode body = response.body(JsonNode.class);
        if (body == null || !body.path("data").isObject()) throw new IllegalStateException("Supplier data unavailable");
        return body.path("data");
    }

    private static void requireDuffelSandbox(JsonNode response) {
        if (!response.path("live_mode").isBoolean() || response.path("live_mode").booleanValue()) {
            throw new IllegalStateException("Supplier sandbox mode could not be verified");
        }
    }

    static String boundedReference(String reference) {
        return reference.isBlank() || reference.length() > 100 ? null : reference;
    }

    static final class Rejected extends RuntimeException {}
}
