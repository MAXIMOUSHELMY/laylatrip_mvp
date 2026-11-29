package com.laylatrip;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "app.demo.enabled=true")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class InvestorDemoIntegrationTest {
    @Autowired MockMvc mvc;

    @Test void demoAccountAndGuidedTripAreAvailableInTestDemoConfiguration() throws Exception {
        // The test profile explicitly opts into demo-only endpoints.
        mvc.perform(post("/api/v1/demo/session"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.auth.accessToken").isNotEmpty());
        mvc.perform(post("/api/v1/assistant/chat")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"message\":\"From Cairo to Dubai for 5 days, budget 20000 EGP, flight and hotel\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.plan.totalEgp").value(17500))
            .andExpect(jsonPath("$.alternatives.length()").value(3));
    }
}
