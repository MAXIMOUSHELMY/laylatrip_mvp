package com.laylatrip;
import com.laylatrip.assistant.TripPlannerService;
import com.laylatrip.catalog.CatalogService;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TripPlannerServiceTest {
    private final TripPlannerService service = new TripPlannerService(new CatalogService());
    @Test void computesMultiNightHotelCostAndAvoidsFalseBudgetClaim() {
        var result = service.plan("I want to travel from Cairo to Dubai for 5 days. My budget is 15,000 EGP. Find me a flight and a hotel.");
        assertNotNull(result.plan());
        assertEquals(4, result.plan().nights());
        assertEquals(6100, result.plan().flightTotalEgp());
        assertEquals(11400, result.plan().hotelTotalEgp());
        assertEquals(17500, result.plan().totalEgp());
        assertFalse(result.plan().withinBudget());
        assertEquals(-2500L, result.plan().differenceToBudgetEgp());
        assertEquals("DXB", result.plan().destination());
    }
    @Test void hotelsOnlyReturnHotelOffers() {
        var r = service.plan("Hotels in Dubai");
        assertNull(r.plan());
        assertFalse(r.offers().isEmpty());
        assertTrue(r.offers().stream().allMatch(x->x.type().equals("HOTEL")));
    }
    @Test void missingDurationPromptsInsteadOfInventingTotal() {
        var r = service.plan("Trip from Cairo to Dubai budget 15000 EGP");
        assertNull(r.plan());
        assertTrue(r.reply().contains("How many nights"));
    }
}
