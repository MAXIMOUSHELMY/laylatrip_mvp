package LaylaTrip.auth.controller;

import LaylaTrip.auth.dto.*;
import LaylaTrip.auth.service.AuthService;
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
    private final boolean legacyRegistration;

    public AuthController(AuthService authService,
            @org.springframework.beans.factory.annotation.Value("${app.auth.legacy-registration:false}") boolean legacyRegistration) {
        this.authService = authService;
        this.legacyRegistration = legacyRegistration;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        if (legacyRegistration) {
            return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request, true));
        }
        try {
            authService.register(request, false);
        } catch (LaylaTrip.exception.EmailAlreadyExistsException ignored) {
            // The public response is indistinguishable from a newly accepted request.
        }
        return ResponseEntity.accepted().build();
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