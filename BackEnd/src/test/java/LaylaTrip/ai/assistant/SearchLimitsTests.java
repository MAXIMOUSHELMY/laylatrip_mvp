package LaylaTrip.ai.assistant;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SearchLimitsTests {
    @Test void arabicBudget() {
        var limits=new SearchLimits();
        limits.accept("عايز فندق في دبي بحد أقصى ١٬٥٠٠ دولار");
        assertTrue(limits.fits(new BigDecimal("1500"),"USD"));
        assertFalse(limits.fits(new BigDecimal("1500.01"),"USD"));
        assertFalse(limits.fits(new BigDecimal("20"),"EUR"));
        limits.accept("خليهم شخصين");
        assertFalse(limits.fits(new BigDecimal("1550"),"USD"));
        limits.accept("USD 1,600");
        assertTrue(limits.fits(new BigDecimal("1550"),"USD"));
        limits.accept("بدون ميزانية");
        assertTrue(limits.fits(new BigDecimal("2000"),"USD"));
    }

    @Test void flightFilters() {
        var limits=new SearchLimits();
        limits.accept("عايز رحلة مباشرة بدون ترانزيت");
        assertTrue(limits.direct);
        assertTrue(SearchLimits.nonstop(0,List.of(0,1)));
        assertFalse(SearchLimits.nonstop(1,List.of(0,1)));
        assertFalse(SearchLimits.nonstop(0,List.of(0,0,1)));
        limits.accept("ينفع ترانزيت");
        assertFalse(limits.direct);
        limits.accept("non-stop flights only");
        assertTrue(limits.direct);
    }

    @Test void hotelIdentity() {
        var key=SearchLimits.hotelKey(" Palm  Inn ","Road","Dubai",1,2,1,"USD");
        assertEquals(key,SearchLimits.hotelKey("palm inn","road","Dubai",1,2,1,"USD"));
        assertNotEquals(key,SearchLimits.hotelKey("Palm Inn","Another road","Dubai",1,2,1,"USD"));
    }

    @Test void packageTotal() {
        var flight=new TravelTools.Offer("f","FLIGHT","ref",new BigDecimal("300"),"USD",0,null,null,null,"dubai",null,null);
        var hotel=new TravelTools.Offer("h","HOTEL","ref",new BigDecimal("200"),"USD",0,null,null,null,"dubai",null,null);
        var offers=List.of(flight,hotel);
        assertEquals(0,TravelTools.compare(offers,new BigDecimal("499"),"USD").comparablePackages());
        assertEquals(1,TravelTools.compare(offers,new BigDecimal("500"),"USD").comparablePackages());
    }
}
