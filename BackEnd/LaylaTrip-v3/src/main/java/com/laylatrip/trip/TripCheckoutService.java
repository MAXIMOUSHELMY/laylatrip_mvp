package com.laylatrip.trip;

import com.laylatrip.common.BadRequestException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.*;

@Service
public class TripCheckoutService {
    private final TripQuoteService quotes;
    private final TripBookingRepository trips;
    public TripCheckoutService(TripQuoteService quotes, TripBookingRepository trips) {
        this.quotes = quotes; this.trips = trips;
    }
    public TripQuoteService.TripQuote preview(String flightId, String hotelId, int nights, int travelers) {
        return quotes.quote(flightId, hotelId, nights, travelers);
    }
    @Transactional
    public TripBooking create(UUID user, String key, String flightId, String hotelId, int nights, int travelers,
                             BigDecimal expectedTotalEgp, boolean acknowledgeDemo) {
        if (!acknowledgeDemo) throw new BadRequestException("Confirm that this is a DEMO itinerary");
        if (key == null || key.isBlank() || key.length() > 100) throw new BadRequestException("Idempotency-Key required (max 100 characters)");
        if (expectedTotalEgp == null) throw new BadRequestException("Expected total is required");
        var existing = trips.findByUserIdAndIdempotencyKey(user, key);
        if (existing.isPresent()) {
            var old = existing.get();
            if (!old.getFlightOfferId().equals(flightId) || !old.getHotelOfferId().equals(hotelId)
                    || old.getNights() != nights || old.getTravelers() != travelers
                    || old.getTotalAmount().compareTo(expectedTotalEgp) != 0)
                throw new IllegalStateException("Idempotency key was already used for a different trip");
            return old;
        }
        var quote = quotes.quote(flightId, hotelId, nights, travelers);
        if (quote.totalEgp().compareTo(expectedTotalEgp) != 0)
            throw new IllegalStateException("Price changed. Review the quote before confirming.");
        // Unique DB constraint protects double-submit across concurrent requests.
        // If racing transactions collide, the caller can safely retry this key.
        return trips.saveAndFlush(new TripBooking(user, key, quote));
    }
    @Transactional(readOnly = true)
    public List<TripBooking> mine(UUID user) { return trips.findAllByUserIdOrderByCreatedAtDesc(user); }
    private TripBooking owned(UUID user, UUID id) {
        return trips.findById(id).filter(t -> t.getUserId().equals(user))
            .orElseThrow(() -> new BadRequestException("Trip not found"));
    }
    @Transactional public TripBooking demoPay(UUID user, UUID id) {
        var trip = owned(user, id); trip.demoPay(); return trip;
    }
    @Transactional public TripBooking cancel(UUID user, UUID id) {
        var trip = owned(user, id); trip.cancel(); return trip;
    }
}
