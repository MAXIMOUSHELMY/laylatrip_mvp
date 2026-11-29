package com.laylatrip.live;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import org.mockito.ArgumentCaptor;

class LiveSearchControllerTest {
    private final ObjectMapper mapper=new ObjectMapper();

    @Test void withoutSupplierTokenNeverReturnsIllustrativePrices() {
        var gateway=new DuffelGateway(mapper, "");
        var controller=new LiveSearchController(gateway);
        assertFalse((boolean)controller.status().get("liveSearchConfigured"));
        var request=new LiveSearchController.FlightSearch(
                List.of(new LiveSearchController.FlightLeg("CAI","DXB",LocalDate.now().plusDays(5))),
                2,0,0,"economy",true);
        assertThrows(ResponseStatusException.class,()->controller.flights(request));
    }

    @Test void flightSearchUsesSupplierPriceNotHardcodedCatalogue() throws Exception {
        DuffelGateway gateway=mock(DuffelGateway.class);
        when(gateway.post(eq("/air/offer_requests?return_offers=true&supplier_timeout=12000"), any()))
                .thenReturn(mapper.readTree("""
                {"data":{"live_mode":true,"offers":[{"id":"off_test","owner":{"name":"Test Carrier"},
                "total_amount":"222.42","total_currency":"USD","slices":[{"segments":[]}] }]}}
                """));
        var controller=new LiveSearchController(gateway);
        var req=new LiveSearchController.FlightSearch(List.of(
                new LiveSearchController.FlightLeg("CAI","DXB",LocalDate.now().plusDays(7))),2,0,0,"economy",true);
        var result=controller.flights(req);
        assertEquals("DUFFEL",result.get("source"));
        assertEquals(true,result.get("liveMode"));
        @SuppressWarnings("unchecked") var offers=(List<Map<String,Object>>)result.get("offers");
        assertEquals("222.42",offers.get(0).get("amount"));
        ArgumentCaptor<Object> payload=ArgumentCaptor.forClass(Object.class);
        verify(gateway).post(anyString(),payload.capture());
        assertTrue(payload.getValue().toString().contains("CAI"));
        assertTrue(payload.getValue().toString().contains("DXB"));
    }

    @Test void staySearchReadsOnlyRatesFromSupplier() throws Exception {
        DuffelGateway gateway=mock(DuffelGateway.class);
        when(gateway.post(eq("/stays/search"),any())).thenReturn(mapper.readTree("""
                {"data":{"results":[{"id":"srr_sample","cheapest_rate_total_amount":"123.00",
                "cheapest_rate_currency":"EUR","accommodation":{"name":"Sample Hotel"}}]}}
                """));
        var controller=new LiveSearchController(gateway);
        var req=new LiveSearchController.StaySearch(25.2048,55.2708,
                LocalDate.now().plusDays(7),LocalDate.now().plusDays(10),2,0,1,false);
        var result=controller.stays(req);
        @SuppressWarnings("unchecked") var stays=(List<Map<String,Object>>)result.get("stays");
        assertEquals("123.00",stays.get(0).get("amount"));
        assertEquals("EUR",stays.get(0).get("currency"));
        verify(gateway).post(eq("/stays/search"),any());
    }
}
