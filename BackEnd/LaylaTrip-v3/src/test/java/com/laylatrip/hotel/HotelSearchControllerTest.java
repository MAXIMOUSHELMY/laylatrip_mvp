package com.laylatrip.hotel;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.laylatrip.live.DuffelGateway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.Map;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class HotelSearchControllerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper mapper;

    @MockBean
    private DuffelGateway supplier;

    @Test
    void citiesEndpointReturnsBilingualCatalog() throws Exception {
        mvc.perform(get("/api/v1/cities?q=دبي"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Dubai"))
                .andExpect(jsonPath("$[0].iataCode").value("DXB"));
    }

    @Test
    void searchResolvesCityNameToCoordinatesAndMapsHotels() throws Exception {
        String fakeResponse = """
                {
                  "data": {
                    "results": [
                      {
                        "id": "srr_00001abc",
                        "cheapest_rate_total_amount": "450.00",
                        "cheapest_rate_currency": "USD",
                        "accommodation": {
                          "name": "Grand Nile Hotel",
                          "rating": 5,
                          "description": "Luxury stay",
                          "photos": [{"url": "https://example.com/hotel.jpg"}],
                          "address": {"line_one": "Corniche El Nil", "city_name": "Cairo", "country_name": "Egypt"},
                          "amenities": [{"type": "wifi"}]
                        }
                      }
                    ]
                  }
                }
                """;
        when(supplier.post(eq("/stays/search"), any()))
                .thenReturn(mapper.readTree(fakeResponse));

        LocalDate checkIn = LocalDate.now().plusDays(10);
        LocalDate checkOut = checkIn.plusDays(3);

        mvc.perform(post("/api/v1/hotels/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "city", "Cairo",
                                "checkIn", checkIn.toString(),
                                "checkOut", checkOut.toString(),
                                "roomsCount", 1,
                                "guestsCount", 2,
                                "freeCancellationOnly", false
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.city").value("Cairo"))
                .andExpect(jsonPath("$.hotels[0].id").value("srr_00001abc"))
                .andExpect(jsonPath("$.hotels[0].name").value("Grand Nile Hotel"))
                .andExpect(jsonPath("$.hotels[0].nights").value(3));
    }

    @Test
    void searchRejectsUnknownCity() throws Exception {
        LocalDate checkIn = LocalDate.now().plusDays(5);
        mvc.perform(post("/api/v1/hotels/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "city", "Atlantis",
                                "checkIn", checkIn.toString(),
                                "checkOut", checkIn.plusDays(2).toString(),
                                "roomsCount", 1,
                                "guestsCount", 2,
                                "freeCancellationOnly", false
                        ))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void revalidateQuoteReturnsPriceAndValidity() throws Exception {
        String fakeQuote = """
                {
                  "data": {
                    "id": "quo_00001xyz",
                    "total_amount": "450.00",
                    "total_currency": "USD",
                    "check_in_date": "2026-12-10",
                    "check_out_date": "2026-12-13",
                    "accommodation": {"name": "Grand Nile Hotel"}
                  }
                }
                """;
        when(supplier.get("/stays/quotes/quo_00001xyz"))
                .thenReturn(mapper.readTree(fakeQuote));

        mvc.perform(post("/api/v1/hotels/offers/revalidate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("offerId", "quo_00001xyz"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.amount").value("450.00"))
                .andExpect(jsonPath("$.currency").value("USD"));
    }
}
