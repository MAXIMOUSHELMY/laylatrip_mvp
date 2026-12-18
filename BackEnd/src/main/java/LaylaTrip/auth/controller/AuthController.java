package LaylaTrip.auth.controller;

import LaylaTrip.auth.dto.*;
import LaylaTrip.auth.service.AuthService;
import LaylaTrip.auth.oauth.GoogleOAuthService;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final GoogleOAuthService googleOAuth;
    private final boolean legacyRegistration;

    public AuthController(AuthService authService, GoogleOAuthService googleOAuth,
            @org.springframework.beans.factory.annotation.Value("${app.auth.legacy-registration:false}") boolean legacyRegistration) {
        this.authService = authService;
        this.googleOAuth = googleOAuth;
        this.legacyRegistration = legacyRegistration;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request, jakarta.servlet.http.HttpServletRequest http) {
        if (legacyRegistration) {
            return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request, true, http.getRemoteAddr()));
        }
        try {
            authService.register(request, false, http.getRemoteAddr());
        } catch (LaylaTrip.exception.EmailAlreadyExistsException ignored) {
            // The public response is indistinguishable from a newly accepted request.
        }
        return ResponseEntity.accepted().build();
    }

    public record GoogleCallback(
            @jakarta.validation.constraints.NotBlank @jakarta.validation.constraints.Size(max=2048) String code,
            @jakarta.validation.constraints.Size(max=512) String redirectUri,
            @jakarta.validation.constraints.Size(max=256) String codeVerifier,
            @jakarta.validation.constraints.Size(max=256) String nonce) {
        @Override public String toString() { return "GoogleCallback[redacted]"; }
    }

    @PostMapping("/oauth/google/callback")
    public ResponseEntity<AuthResponse> googleCallback(@Valid @RequestBody GoogleCallback body) {
        return ResponseEntity.ok(googleOAuth.callback(new GoogleOAuthService.Callback(
                body.code(), body.redirectUri(), body.codeVerifier(), body.nonce())));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request) {

        return ResponseEntity.ok(
                authService.login(request)
        );
    }

    record Refresh(@jakarta.validation.constraints.NotBlank @jakarta.validation.constraints.Size(max=128)
                   String refreshToken) {
        @Override public String toString() { return "Refresh[redacted]"; }
    }

    @PostMapping("/refresh")
    public AuthResponse refresh(@Valid @RequestBody Refresh body) {
        var response = authService.refresh(body.refreshToken());
        if (response == null) throw new LaylaTrip.exception.InvalidCredentialsException();
        return response;
    }

    @GetMapping("/me")
    public Map<String, Object> me(
            @AuthenticationPrincipal Jwt jwt) {

        return Map.of(
                "id", jwt.getSubject(),
                "email", jwt.getClaimAsString("email"),
                "roles", jwt.getClaimAsStringList("roles")
        );
    }
}