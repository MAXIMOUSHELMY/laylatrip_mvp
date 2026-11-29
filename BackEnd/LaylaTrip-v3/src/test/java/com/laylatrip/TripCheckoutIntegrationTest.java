package com.laylatrip;

import com.laylatrip.trip.TripCheckoutService;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import java.math.BigDecimal;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest @Transactional
class TripCheckoutIntegrationTest {
    @Autowired private TripCheckoutService trips;
    @Test void combinedItineraryCanBePaidOnceAndRetrieved() {
        UUID user = UUID.randomUUID(); String key = UUID.randomUUID().toString();
        var quote = trips.preview("FL-CAI-DXB-B", "HT-DXB-2", 4, 1);
        var booking = trips.create(user, key, "FL-CAI-DXB-B", "HT-DXB-2", 4, 1,
            quote.totalEgp(), true);
        assertEquals(booking.getId(), trips.create(user, key, "FL-CAI-DXB-B", "HT-DXB-2", 4, 1,
            quote.totalEgp(), true).getId());
        assertEquals("DEMO_PAID", trips.demoPay(user, booking.getId()).getStatus());
        assertEquals("DEMO_PAID", trips.demoPay(user, booking.getId()).getStatus());
        assertEquals(1, trips.mine(user).size());
    }
    @Test void browserCannotAlterQuotePrice() {
        assertThrows(IllegalStateException.class, () -> trips.create(UUID.randomUUID(), "new-key",
            "FL-CAI-DXB-B", "HT-DXB-2", 4, 1, BigDecimal.ONE, true));
    }
    @Test void cannotSpendOtherUsersTrip() {
        var q = trips.preview("FL-CAI-DXB-B", "HT-DXB-2", 4, 1);
        var booked = trips.create(UUID.randomUUID(), "key-1", "FL-CAI-DXB-B", "HT-DXB-2", 4, 1, q.totalEgp(), true);
        assertThrows(RuntimeException.class, () -> trips.demoPay(UUID.randomUUID(), booked.getId()));
    }
}
