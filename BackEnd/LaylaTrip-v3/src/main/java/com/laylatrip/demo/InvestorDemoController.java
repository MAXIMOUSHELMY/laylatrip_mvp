package com.laylatrip.demo;

import com.laylatrip.auth.AuthService;
import com.laylatrip.auth.LoginRequest;
import com.laylatrip.auth.RegisterRequest;
import com.laylatrip.auth.TokenResponse;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;

/** Demo-profile-only ephemeral persona, never present in a production profile. */
@org.springframework.context.annotation.Profile("!production")
@RestController
@ConditionalOnProperty(name = "app.demo.enabled", havingValue = "true")
@RequestMapping("/api/v1/demo")
public class InvestorDemoController {
    private final AuthService auth;
    public InvestorDemoController(AuthService auth) { this.auth = auth; }
    public record DemoSession(TokenResponse auth, String notice) { }

    @PostMapping("/session")
    public DemoSession session() {
        String email = "investor+" + UUID.randomUUID().toString() + "@laylatrip.example";
        String randomPassword = UUID.randomUUID().toString() + UUID.randomUUID().toString();
        auth.register(new RegisterRequest("Investor", "Demo", email, randomPassword));
        return new DemoSession(auth.login(new LoginRequest(email, randomPassword)),
                "DEMO profile only. No real booking, provider reservation or payment is possible.");
    }
}
