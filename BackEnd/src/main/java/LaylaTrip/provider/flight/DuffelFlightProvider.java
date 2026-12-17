package LaylaTrip.provider.flight;

import LaylaTrip.flight.dto.FlightSearchRequest;
import LaylaTrip.flight.dto.FlightSearchResponse;
import LaylaTrip.location.service.AirportSyncService;
import LaylaTrip.location.service.AirportSyncService.AirportData;

import tools.jackson.databind.JsonNode;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import LaylaTrip.config.SupplierTransport;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.*;

@Component
public class DuffelFlightProvider implements FlightProvider {

    private final RestClient client;
    private final String token;
    private final AirportSyncService airportSyncService;

    public DuffelFlightProvider(
            @Value("${app.duffel.base-url}") String baseUrl,
            @Value("${app.duffel.token}") String token,
            AirportSyncService airportSyncService) {

        this.token = token;
        this.airportSyncService = airportSyncService;

        var factory = SupplierTransport.factory(60000);


        this.client = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .defaultHeader("Duffel-Version", "v2")
                .build();
    }

    @Override
    public String getProviderName() {
        return "DUFFEL";
    }

    @Override
    public List<FlightSearchResponse> search(
            FlightSearchRequest request) {

        if (token == null || !token.startsWith("duffel_test_")) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Duffel API is not configured"
            );
        }

        List<Map<String, Object>> passengers =
                new ArrayList<>();

        for (int i = 0; i < request.adults(); i++) {
            passengers.add(Map.of("type", "adult"));
        }

        for (Integer age : request.minorAges()) {
            passengers.add(Map.of("age", age));
        }

        List<Map<String, String>> slices =
                new ArrayList<>();

        slices.add(Map.of(
                "origin", request.origin(),
                "destination", request.destination(),
                "departure_date",
                request.departureDate().toString()
        ));

        if (request.returnDate() != null) {

            slices.add(Map.of(
                    "origin", request.destination(),
                    "destination", request.origin(),
                    "departure_date",
                    request.returnDate().toString()
            ));
        }

        Map<String, Object> body = Map.of(
                "data", Map.of(
                        "slices", slices,
                        "passengers", passengers,
                        "cabin_class", request.cabinClass(),
                        "max_connections",
                        request.maxConnections() == null
                                ? 1
                                : request.maxConnections()
                )
        );

        JsonNode response;

        try {

            response = client.post()
                    .uri("/air/offer_requests?return_offers=true")
                    .headers(h -> h.setBearerAuth(token))
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(JsonNode.class);

        } catch (RestClientResponseException ex) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Duffel returned HTTP "
                            + ex.getStatusCode().value()
            );

        } catch (RestClientException ex) {

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Flight provider is unavailable"
            );
        }

        List<FlightSearchResponse> results =
                new ArrayList<>();

        Map<String, AirportData> airports =
                new TreeMap<>();

        if (response == null ||
                !response.path("data")
                        .path("offers").isArray()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Invalid flight provider response"
            );
        }

        for (JsonNode offer :
                response.path("data").path("offers")) {

            FlightSearchResponse flight;
            try {
                flight = mapOffer(offer, request);
            } catch (NumberFormatException | java.time.DateTimeException ex) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Invalid flight offer data");
            }

            if (!flight.expiresAt().isAfter(Instant.now())) {
                continue;
            }

            results.add(flight);

            for (JsonNode slice : offer.path("slices")) {

                for (JsonNode segment :
                        slice.path("segments")) {

                    collectAirport(
                            segment.path("origin"),
                            airports
                    );

                    collectAirport(
                            segment.path("destination"),
                            airports
                    );
                }
            }
        }

        airportSyncService.sync(airports.values());

        return results;
    }

    private FlightSearchResponse mapOffer(
            JsonNode offer,
            FlightSearchRequest request) {

        JsonNode slices = offer.path("slices");

        int expectedSlices =
                request.returnDate() == null ? 1 : 2;

        if (!slices.isArray() ||
                slices.size() != expectedSlices) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Invalid flight slices"
            );
        }

        List<FlightSearchResponse.Segment> segments =
                new ArrayList<>();

        Set<String> cabins = new HashSet<>();

        FlightSearchResponse.Segment outboundFirst = null;
        FlightSearchResponse.Segment outboundLast = null;

        int sliceOrder = 0;
        int totalStops = 0;

        for (JsonNode slice : slices) {

            sliceOrder++;

            JsonNode sliceSegments =
                    slice.path("segments");

            if (!sliceSegments.isArray() ||
                    sliceSegments.isEmpty()) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Flight segments are missing"
                );
            }

            totalStops += sliceSegments.size() - 1;

            for (JsonNode segment : sliceSegments) {

                String airline = segment
                        .path("operating_carrier")
                        .path("name").asText();

                String flightNumber = segment
                        .path("marketing_carrier")
                        .path("iata_code").asText()
                        + segment
                        .path("marketing_carrier_flight_number")
                        .asText();

                for (JsonNode passenger :
                        segment.path("passengers")) {

                    String cabin = passenger
                            .path("cabin_class")
                            .asText("");

                    if (!cabin.isBlank()) {
                        cabins.add(cabin);
                    }
                }

                var flightSegment =
                        new FlightSearchResponse.Segment(

                                segment.path("origin")
                                        .path("iata_code").asText(),

                                segment.path("destination")
                                        .path("iata_code").asText(),

                                airline,
                                flightNumber,

                                LocalDateTime.parse(
                                        segment.path("departing_at")
                                                .asText()),

                                LocalDateTime.parse(
                                        segment.path("arriving_at")
                                                .asText()),

                                sliceOrder
                        );

                segments.add(flightSegment);

                if (sliceOrder == 1) {

                    if (outboundFirst == null) {
                        outboundFirst = flightSegment;
                    }

                    outboundLast = flightSegment;
                }
            }
        }

        String cabinClass = cabins.isEmpty()
                ? "unknown"
                : cabins.size() == 1
                ? cabins.iterator().next()
                : "mixed";

        String tripType = expectedSlices == 1
                ? "ONE_WAY"
                : "ROUND_TRIP";

        return new FlightSearchResponse(

                offer.path("id").asText(),

                outboundFirst.origin(),
                outboundLast.destination(),

                outboundFirst.departureAt(),
                outboundLast.arrivalAt(),

                cabinClass,

                new BigDecimal(
                        offer.path("total_amount").asText()),

                offer.path("total_currency").asText(),

                totalStops,

                Instant.parse(
                        offer.path("expires_at").asText()),

                tripType,

                request.returnDate(),

                request.adults(),

                request.minorAges(),

                segments
        );
    }

    private void collectAirport(
            JsonNode airport,
            Map<String, AirportData> airports) {

        String code = airport
                .path("iata_code").asText("");

        String name = airport
                .path("name").asText("");

        String city = airport
                .path("city_name").asText("");

        String country = airport
                .path("iata_country_code").asText("");

        if (city.isBlank()) {

            city = airport.path("city")
                    .path("name").asText("");
        }

        if (!code.matches("[A-Z]{3}") ||
                !country.matches("[A-Z]{2}") ||
                name.isBlank() ||
                city.isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Incomplete airport information"
            );
        }

        airports.putIfAbsent(
                code,
                new AirportData(
                        code, name, city, country
                )
        );
    }
}