package com.laylatrip.transfer;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class TransferControllerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper mapper;

    @Test
    void searchFiltersByPassengerCapacity() throws Exception {
        mvc.perform(get("/api/v1/transfers/search")
                        .param("pickup", "Dubai International (DXB)")
                        .param("dropoff", "Downtown Dubai")
                        .param("passengers", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.transfers").isArray())
                .andExpect(jsonPath("$.transfers[0].maxPassengers").value(6));
    }

    @Test
    void popularRoutesArePubliclyAccessible() throws Exception {
        mvc.perform(get("/api/v1/transfers/popular"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].city").value("Dubai"));
    }

    @Test
    void quoteValidatesCapacityAndCalculatesTotal() throws Exception {
        mvc.perform(post("/api/v1/transfers/quote")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "transferId", "trf_sedan_eco",
                                "passengers", 2,
                                "transferType", "airport"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.amount").value("145.00"));
    }

    @Test
    void quoteRejectsExceedingCapacity() throws Exception {
        mvc.perform(post("/api/v1/transfers/quote")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "transferId", "trf_sedan_eco",
                                "passengers", 6,
                                "transferType", "airport"
                        ))))
                .andExpect(status().isBadRequest());
    }
}
