package com.laylatrip.trip;

import com.laylatrip.catalog.CatalogService;
import com.laylatrip.catalog.Offer;
import com.laylatrip.common.BadRequestException;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.util.Map;

/** Server-side price calculation only. Never accept a price from an AI model or browser. */
@Service
public class TripQuoteService {
    private static final Map<String, String> CITIES = Map.of("DXB", "Dubai", "IST", "Istanbul", "LHR", "London", "CAI", "Cairo");
    private final CatalogService catalog;
    public TripQuoteService(CatalogService catalog) { this.catalog = catalog; }

    public record TripQuote(String mode, Offer flight, Offer hotel, int nights, int travelers,
            BigDecimal flightTotalEgp, BigDecimal hotelTotalEgp, BigDecimal totalEgp,
            String currency, String disclaimer) { }

    public TripQuote quote(String flightOfferId, String hotelOfferId, int nights, int travelers) {
        if (nights < 1 || nights > 60) throw new BadRequestException("Nights must be between 1 and 60");
        if (travelers < 1 || travelers > 9) throw new BadRequestException("Travelers must be between 1 and 9");
        if (flightOfferId == null || hotelOfferId == null) throw new BadRequestException("Select a flight and hotel");
        Offer flight = catalog.get(flightOfferId).orElseThrow(() -> new BadRequestException("Flight not found"));
        Offer hotel = catalog.get(hotelOfferId).orElseThrow(() -> new BadRequestException("Hotel not found"));
        if (!"FLIGHT".equals(flight.type()) || !"HOTEL".equals(hotel.type()))
            throw new BadRequestException("Select one flight and one hotel offer");
        String city = CITIES.get(flight.destination().toUpperCase());
        if (city == null || !city.equalsIgnoreCase(hotel.destination()))
            throw new BadRequestException("Flight and hotel destinations must match");
        if (!"EGP".equals(flight.currency()) || !flight.currency().equals(hotel.currency()))
            throw new BadRequestException("Mismatched currency");
        if (flight.availability() < travelers || hotel.availability() < 1)
            throw new BadRequestException("Sample offer has insufficient demo availability");
        BigDecimal flightTotal = flight.price().multiply(BigDecimal.valueOf(travelers));
        BigDecimal hotelTotal = hotel.price().multiply(BigDecimal.valueOf(nights));
        return new TripQuote("DEMO_NOT_A_REAL_QUOTE", flight, hotel, nights, travelers,
            flightTotal, hotelTotal, flightTotal.add(hotelTotal), "EGP",
            "Illustrative one-way flight plus hotel nights. No dates, taxes, live stock, actual supplier reservation, or real payment.");
    }
}
