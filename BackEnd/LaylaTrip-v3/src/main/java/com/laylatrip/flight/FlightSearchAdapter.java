package com.laylatrip.flight;

import com.laylatrip.live.LiveSearchController;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.*;

/**
 * Public adapter controller aligning frontend /api/v1/flights/* GET & revalidate
 * requests with LiveSearchController without changing existing supplier logic.
 */
@RestController
@RequestMapping("/api/v1/flights")
public class FlightSearchAdapter {

    private final LiveSearchController live;

    public FlightSearchAdapter(LiveSearchController live) {
        this.live = live;
    }

    @GetMapping("/search")
    public Map<String, Object> search(
            @RequestParam String origin,
            @RequestParam String destination,
            @RequestParam(required = false) LocalDate departureDate,
            @RequestParam(required = false) LocalDate returnDate,
            @RequestParam(defaultValue = "1") int adults,
            @RequestParam(defaultValue = "0") int children,
            @RequestParam(defaultValue = "economy") String cabin,
            @RequestParam(defaultValue = "false") boolean directOnly) {

        LocalDate depart = departureDate != null ? departureDate : LocalDate.now().plusDays(14);
        List<LiveSearchController.FlightLeg> legs = new ArrayList<>();
        legs.add(new LiveSearchController.FlightLeg(origin, destination, depart));
        if (returnDate != null) {
            legs.add(new LiveSearchController.FlightLeg(destination, origin, returnDate));
        }

        try {
            return live.flights(new LiveSearchController.FlightSearch(
                    legs, adults, children, 0, cabin, directOnly));
        } catch (org.springframework.web.server.ResponseStatusException ex) {
            if (ex.getStatusCode() == org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE) {
                return Map.of(
                        "source", "LIVE_UNCONFIGURED",
                        "origin", origin.toUpperCase(Locale.ROOT),
                        "destination", destination.toUpperCase(Locale.ROOT),
                        "offers", List.of(),
                        "note", "Live flight search requires DUFFEL_ACCESS_TOKEN on the server."
                );
            }
            throw ex;
        }
    }

    @PostMapping("/offers/revalidate")
    public Map<String, Object> revalidate(@RequestBody Map<String, String> body) {
        String offerId = body.getOrDefault("offerId", "");
        return live.flightOffer(offerId);
    }

    @GetMapping("/trending")
    public List<Map<String, Object>> trending() {
        return List.of(
                Map.of("origin", "RUH", "destination", "DXB", "originCity", "Riyadh", "destinationCity", "Dubai", "currency", "SAR"),
                Map.of("origin", "JED", "destination", "CAI", "originCity", "Jeddah", "destinationCity", "Cairo", "currency", "SAR"),
                Map.of("origin", "RUH", "destination", "LHR", "originCity", "Riyadh", "destinationCity", "London", "currency", "SAR"),
                Map.of("origin", "DXB", "destination", "IST", "originCity", "Dubai", "destinationCity", "Istanbul", "currency", "SAR")
        );
    }
}
