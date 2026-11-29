package com.laylatrip;

import com.laylatrip.trip.TripQuoteService;
import com.laylatrip.catalog.CatalogService;
import com.laylatrip.common.BadRequestException;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

class TripQuoteServiceTest {
    private final TripQuoteService quotes = new TripQuoteService(new CatalogService());
    @Test void pricingIsCalculatedOnServerFromCatalogAndNightCount() {
        var quote = quotes.quote("FL-CAI-DXB-B", "HT-DXB-2", 4, 2);
        assertEquals(0, quote.flightTotalEgp().compareTo(BigDecimal.valueOf(12200)));
        assertEquals(0, quote.hotelTotalEgp().compareTo(BigDecimal.valueOf(11400)));
        assertEquals(0, quote.totalEgp().compareTo(BigDecimal.valueOf(23600)));
    }
    @Test void mismatchedFlightAndHotelDestinationIsRejected() {
        assertThrows(BadRequestException.class,
            () -> quotes.quote("FL-CAI-DXB-B", "HT-IST-1", 4, 1));
    }
    @Test void invalidNightCountIsRejected() {
        assertThrows(BadRequestException.class,
            () -> quotes.quote("FL-CAI-DXB-B", "HT-DXB-2", 0, 1));
    }
}
