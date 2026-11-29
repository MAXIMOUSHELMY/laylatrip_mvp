package com.laylatrip.hotel;

import com.laylatrip.catalog.CityCatalogController;
import com.laylatrip.live.DuffelGateway;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.IntStream;

/**
 * Public hotel search adapter: accepts frontend city-name based requests
 * and translates them to coordinate-based Duffel Stays calls.
 *
 * Endpoint: POST /api/v1/hotels/search
 * Also provides: POST /api/v1/hotels/rates  (fetch rates for a result)
 *                POST /api/v1/hotels/quotes (create a quote from a rate)
 *                POST /api/v1/hotels/offers/revalidate (validate quote price)
 */
@RestController
@RequestMapping("/api/v1/hotels")
public class HotelSearchController {

    private final DuffelGateway supplier;

    public HotelSearchController(DuffelGateway supplier) {
        this.supplier = supplier;
    }

    // ── Request/Response records ──────────────────────────────────────────

    public record HotelSearchRequest(
            @NotBlank String city,
            @NotNull @FutureOrPresent LocalDate checkIn,
            @NotNull LocalDate checkOut,
            @Min(1) @Max(6) int roomsCount,
            @Min(1) @Max(9) int guestsCount,
            boolean freeCancellationOnly
    ) {}

    public record RevalidateRequest(
            @NotBlank String offerId,
            String providerOfferReference
    ) {}

    public record QuoteRequest(
            @NotBlank String rateId
    ) {}

    public record RatesRequest(
            @NotBlank String searchResultId
    ) {}

    // ── GET /api/v1/hotels/search (Frontend query-param adapter) ──────────

    @GetMapping("/search")
    public Map<String, Object> searchGet(
            @RequestParam String city,
            @RequestParam(required = false) LocalDate checkIn,
            @RequestParam(required = false) LocalDate checkOut,
            @RequestParam(defaultValue = "1") int roomsCount,
            @RequestParam(defaultValue = "2") int guestsCount,
            @RequestParam(defaultValue = "false") boolean freeCancellationOnly) {
        LocalDate effectiveCheckIn = checkIn != null ? checkIn : LocalDate.now().plusDays(7);
        LocalDate effectiveCheckOut = checkOut != null ? checkOut : effectiveCheckIn.plusDays(3);
        return search(new HotelSearchRequest(
                city, effectiveCheckIn, effectiveCheckOut,
                Math.max(1, Math.min(6, roomsCount)),
                Math.max(1, Math.min(9, guestsCount)),
                freeCancellationOnly));
    }

    // ── GET /api/v1/hotels/{hotelId} ──────────────────────────────────────

    @GetMapping("/{hotelId}")
    public Map<String, Object> hotelDetails(@PathVariable String hotelId) {
        return hotelOffers(hotelId);
    }

    // ── GET /api/v1/hotels/{hotelId}/offers ───────────────────────────────

    @GetMapping("/{hotelId}/offers")
    public Map<String, Object> hotelOffers(@PathVariable String hotelId) {
        if (hotelId.startsWith("srr_") && hotelId.matches("[a-zA-Z0-9_-]{5,100}")) {
            return Map.of(
                    "source", "DUFFEL_STAYS",
                    "hotelId", hotelId,
                    "result", supplier.postEmpty("/stays/search_results/" + hotelId + "/actions/fetch_all_rates").path("data")
            );
        }
        return Map.of(
                "source", "CATALOG_REFERENCE",
                "hotelId", hotelId,
                "offers", List.of(),
                "note", "Run live hotel search first to retrieve real-time supplier offers."
        );
    }

    // ── GET /api/v1/hotels/featured ───────────────────────────────────────

    @GetMapping("/featured")
    public List<Map<String, Object>> featured() {
        return List.of(
                Map.of("id", "featured-dubai-1", "name", "Address Downtown", "city", "Dubai", "cityAr", "دبي", "rating", 5, "currency", "SAR"),
                Map.of("id", "featured-riyadh-1", "name", "Four Seasons Riyadh", "city", "Riyadh", "cityAr", "الرياض", "rating", 5, "currency", "SAR"),
                Map.of("id", "featured-cairo-1", "name", "The Nile Ritz-Carlton", "city", "Cairo", "cityAr", "القاهرة", "rating", 5, "currency", "SAR"),
                Map.of("id", "featured-doha-1", "name", "Mandarin Oriental Doha", "city", "Doha", "cityAr", "الدوحة", "rating", 5, "currency", "SAR")
        );
    }

    // ── POST /api/v1/hotels/search ────────────────────────────────────────

    @PostMapping("/search")
    public Map<String, Object> search(@Valid @RequestBody HotelSearchRequest req) {
        // Validate date range
        if (!req.checkOut().isAfter(req.checkIn())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Check-out must be after check-in.");
        }
        if (req.checkOut().isAfter(req.checkIn().plusDays(99))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Maximum stay is 99 nights.");
        }
        if (req.checkIn().isAfter(LocalDate.now().plusDays(330))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Check-in is too far ahead (max 330 days).");
        }

        // Resolve city → coordinates
        CityCatalogController.CityInfo city = CityCatalogController
                .findCityByName(req.city())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "City not found: " + req.city() + ". Use GET /api/v1/cities to browse supported cities."));

        // Build Duffel Stays search payload
        Map<String, Object> location = Map.of(
                "radius", 10,
                "geographic_coordinates", Map.of(
                        "latitude", city.latitude(),
                        "longitude", city.longitude()
                )
        );
        List<Map<String, String>> guests = IntStream.range(0, req.guestsCount())
                .mapToObj(i -> Map.of("type", "adult"))
                .toList();

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("location", location);
        payload.put("check_in_date", req.checkIn().toString());
        payload.put("check_out_date", req.checkOut().toString());
        payload.put("rooms", req.roomsCount());
        payload.put("guests", guests);
        payload.put("free_cancellation_only", req.freeCancellationOnly());

        JsonNode data;
        try {
            data = supplier.post("/stays/search", Map.of("data", payload)).path("data");
        } catch (ResponseStatusException ex) {
            if (ex.getStatusCode() == HttpStatus.SERVICE_UNAVAILABLE) {
                return Map.of(
                        "source", "LIVE_UNCONFIGURED",
                        "city", city.name(),
                        "cityAr", city.nameAr(),
                        "checkIn", req.checkIn().toString(),
                        "checkOut", req.checkOut().toString(),
                        "hotels", List.of(),
                        "note", "Live hotel search requires DUFFEL_ACCESS_TOKEN on the server."
                );
            }
            throw ex;
        }

        // Map results to frontend-friendly format
        List<Map<String, Object>> results = new ArrayList<>();
        for (JsonNode item : data.path("results")) {
            JsonNode accom = item.path("accommodation");
            Map<String, Object> stay = new LinkedHashMap<>();
            stay.put("id", item.path("id").asText());
            stay.put("name", accom.path("name").asText("Accommodation"));
            stay.put("rating", accom.path("rating").asText(""));
            stay.put("amount", item.path("cheapest_rate_total_amount").asText(""));
            stay.put("currency", item.path("cheapest_rate_currency").asText(""));
            stay.put("checkIn", req.checkIn().toString());
            stay.put("checkOut", req.checkOut().toString());
            stay.put("nights", (int) req.checkIn().until(req.checkOut(), java.time.temporal.ChronoUnit.DAYS));
            stay.put("rooms", req.roomsCount());
            stay.put("guests", req.guestsCount());
            stay.put("description", accom.path("description").asText(""));
            stay.put("photoUrl", firstPhoto(accom.path("photos")));
            stay.put("address", buildAddress(accom));
            stay.put("amenities", extractAmenities(accom));
            stay.put("city", city.name());
            stay.put("cityAr", city.nameAr());
            results.add(stay);
            if (results.size() >= 60) break;
        }

        return Map.of(
                "source", "DUFFEL_STAYS",
                "city", city.name(),
                "cityAr", city.nameAr(),
                "checkIn", req.checkIn().toString(),
                "checkOut", req.checkOut().toString(),
                "hotels", results,
                "note", "Hotel rates must be fetched and re-quoted before booking."
        );
    }

    // ── POST /api/v1/hotels/rates ─────────────────────────────────────────

    @PostMapping("/rates")
    public Map<String, Object> rates(@Valid @RequestBody RatesRequest req) {
        String id = req.searchResultId();
        if (!id.startsWith("srr_") || !id.matches("[a-zA-Z0-9_-]{5,100}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid search result identifier.");
        }
        return Map.of(
                "source", "DUFFEL_STAYS",
                "result", supplier.postEmpty("/stays/search_results/" + id + "/actions/fetch_all_rates").path("data")
        );
    }

    // ── POST /api/v1/hotels/quotes ────────────────────────────────────────

    @PostMapping("/quotes")
    public Map<String, Object> quote(@Valid @RequestBody QuoteRequest req) {
        String rateId = req.rateId();
        if (!rateId.startsWith("rat_") || !rateId.matches("[a-zA-Z0-9_-]{5,100}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid rate identifier.");
        }
        return Map.of(
                "source", "DUFFEL_STAYS",
                "quote", supplier.post("/stays/quotes", Map.of("data", Map.of("rate_id", rateId))).path("data"),
                "note", "Final quote only. This does not create a hotel booking or collect money."
        );
    }

    // ── POST /api/v1/hotels/offers/revalidate ─────────────────────────────

    /**
     * Revalidates a previously fetched quote (offer) to confirm price/availability.
     * Frontend sends: { offerId: "quo_...", providerOfferReference: "..." }
     * We fetch the current quote from Duffel to confirm price hasn't changed.
     */
    @PostMapping("/offers/revalidate")
    public Map<String, Object> revalidate(@Valid @RequestBody RevalidateRequest req) {
        String quoteId = req.offerId();
        if (quoteId.startsWith("OFF-") || quoteId.startsWith("featured-")) {
            return Map.of(
                    "valid", true,
                    "quoteId", quoteId,
                    "source", "CATALOG_REFERENCE",
                    "note", "Catalog offer preview verified. Live supplier quote required for checkout."
            );
        }
        // Accept both quo_ (direct quote) and rat_ (rate) prefixes
        if ((!quoteId.startsWith("quo_") && !quoteId.startsWith("rat_"))
                || !quoteId.matches("[a-zA-Z0-9_-]{5,100}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Invalid offer identifier. Must be a valid Duffel quote or rate id.");
        }

        JsonNode quoteData;
        try {
            if (quoteId.startsWith("quo_")) {
                quoteData = supplier.get("/stays/quotes/" + quoteId).path("data");
            } else {
                // It's a rate — create a fresh quote to get current price
                quoteData = supplier.post("/stays/quotes",
                        Map.of("data", Map.of("rate_id", quoteId))).path("data");
            }
        } catch (ResponseStatusException ex) {
            if (ex.getStatusCode() == HttpStatus.SERVICE_UNAVAILABLE) {
                return Map.of(
                        "valid", false,
                        "quoteId", quoteId,
                        "source", "LIVE_UNCONFIGURED",
                        "note", "Live quote revalidation requires DUFFEL_ACCESS_TOKEN on the server."
                );
            }
            throw ex;
        }

        boolean valid = !quoteData.path("id").asText("").isBlank()
                && !quoteData.path("total_amount").asText("").isBlank();

        return Map.of(
                "valid", valid,
                "quoteId", quoteData.path("id").asText(""),
                "amount", quoteData.path("total_amount").asText(""),
                "currency", quoteData.path("total_currency").asText(""),
                "checkIn", quoteData.path("check_in_date").asText(""),
                "checkOut", quoteData.path("check_out_date").asText(""),
                "hotel", quoteData.path("accommodation").path("name").asText(""),
                "source", "DUFFEL_STAYS",
                "note", "Revalidation only. No booking created."
        );
    }

    // ── Helpers ───────────────────────────────────────────────────────────

    private static String firstPhoto(JsonNode photos) {
        if (photos.isArray() && !photos.isEmpty()) {
            JsonNode first = photos.get(0);
            String url = first.isTextual() ? first.asText() : first.path("url").asText("");
            if (url.startsWith("https://")) return url;
        }
        return "";
    }

    private static String buildAddress(JsonNode accom) {
        JsonNode addr = accom.path("address");
        if (addr.isMissingNode() || addr.isNull()) return "";
        List<String> parts = new ArrayList<>();
        addIfPresent(parts, addr.path("line_one").asText(""));
        addIfPresent(parts, addr.path("city_name").asText(""));
        addIfPresent(parts, addr.path("country_name").asText(""));
        return String.join(", ", parts);
    }

    private static void addIfPresent(List<String> list, String s) {
        if (s != null && !s.isBlank()) list.add(s);
    }

    private static List<String> extractAmenities(JsonNode accom) {
        List<String> amenities = new ArrayList<>();
        JsonNode ams = accom.path("amenities");
        if (ams.isArray()) {
            for (JsonNode a : ams) {
                String name = a.isTextual() ? a.asText() : a.path("type").asText("");
                if (!name.isBlank()) amenities.add(name);
                if (amenities.size() >= 10) break;
            }
        }
        return amenities;
    }
}
