package com.laylatrip;
import com.laylatrip.catalog.CatalogService;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class CatalogServiceTest {
 private final CatalogService catalog=new CatalogService();
 @Test void filterFlightsByDestination(){var result=catalog.search("FLIGHT","DXB","CAI","price");assertEquals(2,result.size());assertEquals("FL-CAI-DXB-B",result.get(0).id());}
 @Test void hotelSearchFindsDubai(){assertEquals(2,catalog.search("HOTEL","Dubai","","price").size());}
 @Test void missingOfferReturnsEmpty(){assertTrue(catalog.get("missing").isEmpty());}
}
