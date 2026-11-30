package LaylaTrip.config;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PrivilegedStepUpTests {
    private final Instant now=Instant.parse("2026-11-30T10:00:00Z");

    @Test
    void proofRequiresHardwareMethodsFreshnessAudienceAndExactSession() {
        var valid=proof(List.of("hwk"),now.minusSeconds(20),"session-a","laylatrip-admin-step-up");
        assertTrue(PrivilegedStepUp.validClaims(valid,"staff-a","session-a","webauthn-policy",now));
        assertFalse(PrivilegedStepUp.validClaims(valid,"staff-b","session-a","webauthn-policy",now));
        assertFalse(PrivilegedStepUp.validClaims(valid,"staff-a","session-b","webauthn-policy",now));
        assertFalse(PrivilegedStepUp.validClaims(valid,"staff-a","session-a","different-policy",now));
        assertFalse(PrivilegedStepUp.validClaims(proof(List.of("otp"),now.plusSeconds(1),"session-a","laylatrip-admin-step-up"),
                "staff-a","session-a","webauthn-policy",now));
        assertFalse(PrivilegedStepUp.validClaims(proof(List.of("hwk"),now.minusSeconds(300),"session-a","laylatrip-admin-step-up"),
                "staff-a","session-a","webauthn-policy",now));
        assertFalse(PrivilegedStepUp.validClaims(proof(List.of("hwk"),now.minusSeconds(20),"session-a","different-audience"),
                "staff-a","session-a","webauthn-policy",now));
    }

    @Test
    void productionAndUnapprovedSupplierHostsFailBeforeNetwork() {
        var production=new org.springframework.mock.env.MockEnvironment();
        production.setActiveProfiles("production");
        assertThrows(IllegalStateException.class,
                ()->ProductionGate.blockUnapprovedProduction(production).postProcessBeanFactory(null));

        var staging=new org.springframework.mock.env.MockEnvironment()
                .withProperty("app.duffel.base-url","https://api.duffel.com.example.test");
        staging.setActiveProfiles("staging");
        assertThrows(IllegalStateException.class,
                ()->ProductionGate.blockUnapprovedProduction(staging).postProcessBeanFactory(null));
    }

    @Test
    void requiredProofModeFailsWithoutTrustedIssuer() {
        assertThrows(IllegalStateException.class,()->new PrivilegedStepUp(null,java.time.Clock.systemUTC(),"","","",true));
        assertDoesNotThrow(()->new PrivilegedStepUp(null,java.time.Clock.systemUTC(),"","","",false));
    }

    private Jwt proof(List<String> amr,Instant authenticated,String session,String audience) {
        return Jwt.withTokenValue("synthetic").header("alg","RS256").subject("staff-a").audience(List.of(audience))
                .expiresAt(now.plusSeconds(60)).claim("jti","proof-id").claim("auth_time",authenticated.getEpochSecond())
                .claim("laylatrip_sid",session).claim("acr","webauthn-policy").claim("amr",amr).build();
    }
}
