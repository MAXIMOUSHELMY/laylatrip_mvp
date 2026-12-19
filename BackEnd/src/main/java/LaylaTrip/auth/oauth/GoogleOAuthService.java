package LaylaTrip.auth.oauth;

import LaylaTrip.auth.dto.AuthResponse;
import LaylaTrip.auth.service.AuthService;
import LaylaTrip.exception.InvalidCredentialsException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;

/** Real Google Authorization Code (+PKCE) exchange and ID-token validation. */
@Service
public class GoogleOAuthService {
    private final AuthService authService;
    private final String clientId, clientSecret, configuredRedirect;
    private final ObjectMapper mapper = new ObjectMapper();
    private volatile JwtDecoder decoder;

    public GoogleOAuthService(AuthService authService,
            @Value("${app.oauth.google.client-id:}") String clientId,
            @Value("${app.oauth.google.client-secret:}") String clientSecret,
            @Value("${app.oauth.google.redirect-uri:}") String configuredRedirect) {
        this.authService = authService;
        this.clientId = clientId; this.clientSecret = clientSecret;
        this.configuredRedirect = configuredRedirect;
    }

    public record Callback(String code, String redirectUri, String codeVerifier, String nonce) {
        @Override public String toString() { return "Callback[redacted]"; }
    }

    public AuthResponse callback(Callback cb) {
        if (clientId.isBlank() || clientSecret.isBlank() || cb.code() == null || cb.code().isBlank())
            throw new InvalidCredentialsException();
        String redirect = resolveRedirect(cb.redirectUri());
        String idToken = exchange(cb, redirect);
        Jwt jwt = decoder().decode(idToken); // signature (Google JWKS), iss, aud, exp/nbf
        Boolean verified = jwt.getClaim("email_verified");
        String email = jwt.getClaimAsString("email");
        if (!Boolean.TRUE.equals(verified) || email == null || jwt.getSubject() == null)
            throw new InvalidCredentialsException();
        if (cb.nonce() != null && !cb.nonce().isBlank()
                && !cb.nonce().equals(jwt.getClaimAsString("nonce")))
            throw new InvalidCredentialsException();
        return authService.googleLogin(jwt.getSubject(), email,
                jwt.getClaimAsString("name"));
    }

    private String resolveRedirect(String requested) {
        if (!configuredRedirect.isBlank()) {
            if (requested != null && !requested.isBlank() && !configuredRedirect.equals(requested)
                    && !sameCallbackPath(requested))
                throw new InvalidCredentialsException();
            // Preview/production/local each set their own GOOGLE_REDIRECT_URI;
            // a requested URI on the fixed callback path is used as-is so one
            // backend can serve its configured origin exactly as registered.
            return (requested == null || requested.isBlank()) ? configuredRedirect : requested;
        }
        if (requested == null || !sameCallbackPath(requested))
            throw new InvalidCredentialsException();
        return requested;
    }

    private boolean sameCallbackPath(String uri) {
        try {
            URI u = URI.create(uri);
            boolean local = "localhost".equals(u.getHost()) || "127.0.0.1".equals(u.getHost());
            return (local || "https".equals(u.getScheme()))
                    && "/oauth/callback".equals(u.getPath());
        } catch (Exception e) { return false; }
    }

    private String exchange(Callback cb, String redirect) {
        StringBuilder form = new StringBuilder()
            .append("code=").append(enc(cb.code()))
            .append("&client_id=").append(enc(clientId))
            .append("&client_secret=").append(enc(clientSecret))
            .append("&redirect_uri=").append(enc(redirect))
            .append("&grant_type=authorization_code");
        if (cb.codeVerifier() != null && !cb.codeVerifier().isBlank())
            form.append("&code_verifier=").append(enc(cb.codeVerifier()));
        try {
            HttpResponse<String> res = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(10)).build()
                .send(HttpRequest.newBuilder(URI.create("https://oauth2.googleapis.com/token"))
                    .timeout(Duration.ofSeconds(15))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(form.toString())).build(),
                    HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() != 200) throw new InvalidCredentialsException();
            JsonNode id = mapper.readTree(res.body()).get("id_token");
            if (id == null || id.asText().isBlank()) throw new InvalidCredentialsException();
            return id.asText();
        } catch (InvalidCredentialsException e) { throw e; }
          catch (Exception e) { throw new InvalidCredentialsException(); }
    }

    private JwtDecoder decoder() {
        if (decoder == null) {
            NimbusJwtDecoder d = NimbusJwtDecoder
                .withJwkSetUri("https://www.googleapis.com/oauth2/v3/certs").build();
            OAuth2TokenValidator<Jwt> v = new DelegatingOAuth2TokenValidator<>(List.of(
                new JwtTimestampValidator(),
                new JwtIssuerValidator("https://accounts.google.com"),
                jwt -> jwt.getAudience().contains(clientId)
                    ? org.springframework.security.oauth2.core.OAuth2TokenValidatorResult.success()
                    : org.springframework.security.oauth2.core.OAuth2TokenValidatorResult.failure(
                        new org.springframework.security.oauth2.core.OAuth2Error("invalid_audience"))));
            d.setJwtValidator(v);
            decoder = d;
        }
        return decoder;
    }

    private static String enc(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }
}
