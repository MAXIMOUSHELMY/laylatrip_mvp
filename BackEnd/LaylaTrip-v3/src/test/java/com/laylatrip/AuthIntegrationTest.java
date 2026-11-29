package com.laylatrip;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.laylatrip.user.UserRepository;
import java.util.Map;
import java.util.Base64;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@SpringBootTest @AutoConfigureMockMvc
class AuthIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired UserRepository users;
    @Autowired org.springframework.jdbc.core.JdbcTemplate db;
    @BeforeEach void clean(){users.deleteAll();}
    private String registerBody() throws Exception {
        return json.writeValueAsString(Map.of("firstName","Layla","lastName","Tester","email","LAYLA@example.com","password","StrongPass123!"));
    }
    @Test void registrationLoginAndProtectedMe() throws Exception {
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(registerBody()))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.email").value("layla@example.com"));
        var response=mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(Map.of("email","layla@example.com","password","StrongPass123!"))))
            .andExpect(status().isOk()).andExpect(jsonPath("$.accessToken").isNotEmpty()).andReturn();
        String token=json.readTree(response.getResponse().getContentAsString()).get("accessToken").asText();
        String headerJson = new String(Base64.getUrlDecoder().decode(token.split("\\.")[0]), StandardCharsets.UTF_8);
        org.junit.jupiter.api.Assertions.assertEquals("HS256", json.readTree(headerJson).get("alg").asText());
        mvc.perform(get("/api/v1/users/me").header("Authorization","Bearer "+token))
            .andExpect(status().isOk()).andExpect(jsonPath("$.firstName").value("Layla"));
        db.update("UPDATE app_users SET session_version=session_version+1 WHERE email=?", "layla@example.com");
        mvc.perform(get("/api/v1/users/me").header("Authorization","Bearer "+token))
            .andExpect(status().isUnauthorized());
    }
    @Test void optionalInternationalPhoneIsStoredWithoutSmsVerification() throws Exception {
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(Map.of("firstName","Amina","lastName","Traveler",
                "email","amina@example.com","password","StrongPass123!",
                "phoneCountryCode","+966","phoneNumber","501234567"))))
            .andExpect(status().isCreated());
        var saved=users.findByEmail("amina@example.com").orElseThrow();
        org.junit.jupiter.api.Assertions.assertEquals("+966", saved.getPhoneCountryCode());
        org.junit.jupiter.api.Assertions.assertEquals("501234567", saved.getPhoneNumber());
    }
    @Test void phoneWithoutDialCodeOrInvalidFormatIsRejected() throws Exception {
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(Map.of("firstName","Layla","lastName","Tester",
                "email","contact@example.com","password","StrongPass123!",
                "phoneNumber","501234567")))).andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(Map.of("firstName","Layla","lastName","Tester",
                "email","contact2@example.com","password","StrongPass123!",
                "phoneCountryCode","+966","phoneNumber","not-a-number"))))
            .andExpect(status().isBadRequest());
    }
    @Test void duplicateEmailReturnsConflict() throws Exception {
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(registerBody())).andExpect(status().isCreated());
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(registerBody()))
            .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("EMAIL_ALREADY_USED"));
    }
    @Test void invalidInputAndNoTokenAreRejected() throws Exception {
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
            .content("{\"firstName\":\"\",\"lastName\":\"X\",\"email\":\"wrong\",\"password\":\"short\"}"))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        mvc.perform(get("/api/v1/users/me")).andExpect(status().isUnauthorized());
    }
}
