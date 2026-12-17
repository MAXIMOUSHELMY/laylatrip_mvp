package LaylaTrip.provider.hotel;

import LaylaTrip.hotel.dto.HotelSearchRequest;
import LaylaTrip.hotel.dto.HotelSearchResponse;
import LaylaTrip.hotel.dto.HotelSearchResponse.RoomRate;
import LaylaTrip.hotel.dto.HotelSearchResponse.Fee;

import tools.jackson.databind.JsonNode;
import LaylaTrip.provider.ProviderMoney;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import LaylaTrip.config.SupplierTransport;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.*;

@Component
public class LiteApiHotelProvider implements HotelProvider {

    private final RestClient client;
    private final String apiKey;

    public LiteApiHotelProvider(
            @Value("${app.liteapi.base-url}") String baseUrl,
            @Value("${app.liteapi.api-key}") String apiKey) {

        this.apiKey = apiKey;

        var factory = SupplierTransport.factory(60000);


        this.client = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .defaultHeader("Accept", "application/json")
                .build();
    }

    @Override
    public String getProviderName() {
        return "LITEAPI";
    }

    @Override
    public List<HotelSearchResponse> search(
            HotelSearchRequest request) {

        if (apiKey == null || !apiKey.startsWith("sand_")) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "LiteAPI is not configured");
        }

        int limit = request.limit() == null
                ? 20 : request.limit();

        try {

            JsonNode hotelResponse = client.get()
                    .uri(builder -> builder
                            .path("/v3.0/data/hotels")
                            .queryParam("countryCode",
                                    request.countryCode())
                            .queryParam("cityName",
                                    request.city().trim())
                            .queryParam("limit", limit)
                            .build())
                    .header("X-API-Key", apiKey)
                    .retrieve()
                    .body(JsonNode.class);

            JsonNode hotels = extractData(hotelResponse);

            Map<String, JsonNode> hotelMap =
                    new LinkedHashMap<>();

            for (JsonNode hotel : hotels) {

                String id = hotel.path("id").asText("");

                if (!id.isBlank()) {
                    hotelMap.put(id, hotel);
                }
            }

            if (hotelMap.isEmpty()) {
                return List.of();
            }

            List<Map<String, Object>> occupancies =
                    new ArrayList<>();

            for (var occupancy : request.occupancies()) {

                occupancies.add(Map.of(
                        "adults", occupancy.adults(),
                        "children", occupancy.children()
                ));
            }

            Map<String, Object> ratesBody = Map.of(
                    "hotelIds",
                    new ArrayList<>(hotelMap.keySet()),

                    "checkin",
                    request.checkIn().toString(),

                    "checkout",
                    request.checkOut().toString(),

                    "currency", request.currency(),

                    "guestNationality",
                    request.guestNationality(),

                    "occupancies", occupancies
            );

            JsonNode ratesResponse = client.post()
                    .uri("/v3.0/hotels/rates")
                    .header("X-API-Key", apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(ratesBody)
                    .retrieve()
                    .body(JsonNode.class);

            return mapOffers(
                    extractData(ratesResponse),
                    hotelMap,
                    request
            );

        } catch (RestClientResponseException ex) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "LiteAPI returned HTTP "
                            + ex.getStatusCode().value());

        } catch (RestClientException ex) {

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Hotel provider unavailable");
        }
    }

    private JsonNode extractData(JsonNode response) {

        if (response == null ||
                !response.path("data").isArray()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Invalid LiteAPI response");
        }

        return response.path("data");
    }

    private List<HotelSearchResponse> mapOffers(
            JsonNode data,
            Map<String, JsonNode> hotelMap,
            HotelSearchRequest request) {

        List<HotelSearchResponse> results =
                new ArrayList<>();

        int guestsCount = request.occupancies()
                .stream()
                .mapToInt(o -> o.adults()
                        + o.children().size())
                .sum();

        for (JsonNode item : data) {

            String hotelId =
                    item.path("hotelId").asText("");

            JsonNode hotel = hotelMap.get(hotelId);

            if (hotel == null) {
                continue;
            }

            String hotelName =
                    hotel.path("name").asText("");

            if (hotelName.isBlank()) {
                continue;
            }

            for (JsonNode offer : item.path("roomTypes")) {

                String offerId =
                        offer.path("offerId").asText("");

                JsonNode retailRate =
                        offer.path("offerRetailRate");

                BigDecimal price =
                        decimal(retailRate.path("amount"));

                String currency =
                        retailRate.path("currency").asText("");

                if (offerId.isBlank() ||
                        !ProviderMoney.fitsOfferStorage(price, currency) ||
                        price.signum() <= 0 ||
                        !currency.equals(request.currency())) {

                    continue;
                }

                List<RoomRate> rooms = new ArrayList<>();

                for (JsonNode rate : offer.path("rates")) {

                    rooms.add(mapRoom(rate));
                }

                Set<Integer> roomNumbers = new HashSet<>();

                for (RoomRate room : rooms) {

                    if (room.occupancyNumber() >= 1 &&
                            room.occupancyNumber()
                                    <= request.occupancies().size()) {

                        roomNumbers.add(
                                room.occupancyNumber());
                    }
                }

                if (rooms.size() != request.occupancies().size()
                        || roomNumbers.size()
                        != request.occupancies().size()) {

                    continue;
                }

                JsonNode suggested =
                        offer.path("suggestedSellingPrice");

                BigDecimal suggestedPrice =
                        currency.equals(
                                suggested.path("currency").asText(""))
                        ? decimal(suggested.path("amount"))
                        : null;

                results.add(new HotelSearchResponse(

                        hotelId,
                        offerId,

                        hotelName,

                        hotel.path("city")
                                .asText(request.city()),

                        request.countryCode(),

                        hotel.path("address").asText(""),

                        decimal(hotel.path("stars")),

                        hotel.path("main_photo").asText(""),

                        request.checkIn(),
                        request.checkOut(),

                        request.occupancies().size(),

                        guestsCount,

                        price,
                        currency,

                        suggestedPrice,

                        List.copyOf(rooms)
                ));
            }
        }

        results.sort(
                Comparator.comparing(
                        HotelSearchResponse::totalPrice)
        );

        return results;
    }

    private RoomRate mapRoom(JsonNode rate) {

        JsonNode cancellation =
                rate.path("cancellationPolicies");

        List<Fee> fees = new ArrayList<>();

        for (JsonNode fee : rate.path("retailRate")
                .path("taxesAndFees")) {

            BigDecimal amount =
                    decimal(fee.path("amount"));

            String currency =
                    fee.path("currency").asText("");

            if (amount == null ||
                    !currency.matches("[A-Z]{3}")) {
                continue;
            }

            fees.add(new Fee(

                    amount,

                    currency,

                    fee.path("description").asText(""),

                    fee.path("included").asBoolean(false)
            ));
        }

        return new RoomRate(

                rate.path("rateId").asText(""),

                rate.path("name").asText(""),

                rate.path("occupancyNumber").asInt(0),

                rate.path("adultCount").asInt(0),

                rate.path("childCount").asInt(0),

                rate.path("boardType").asText(""),

                rate.path("boardName").asText(""),

                cancellation.path("refundableTag")
                        .asText(""),

                cancellation.isMissingNode()
                        || cancellation.isNull()
                        ? null : cancellation.toString(),

                List.copyOf(fees)
        );
    }

    private BigDecimal decimal(JsonNode node) {

        if (node.isMissingNode() || node.isNull()) {
            return null;
        }

        try {
            return new BigDecimal(node.asText());

        } catch (NumberFormatException ex) {
            return null;
        }
    }
}