package com.laylatrip.catalog;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class PublicDiscoveryControllerTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void activitiesEndpointFiltersByCity() throws Exception {
        mvc.perform(get("/api/v1/activities").param("city", "Dubai"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].city").value("Dubai"));
    }

    @Test
    void cruisesAndPackagesEndpointsReturnCatalog() throws Exception {
        mvc.perform(get("/api/v1/cruises"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").exists());

        mvc.perform(get("/api/v1/packages"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").exists());
    }
}
