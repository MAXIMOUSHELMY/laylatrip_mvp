package LaylaTrip.config;

import org.springframework.beans.factory.annotation.Value;
import LaylaTrip.account.AccountSessions;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.server.resource.authentication.*;
import org.springframework.security.web.SecurityFilterChain;
import jakarta.servlet.DispatcherType;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.util.Base64;

@Configuration
@org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    public SecretKey jwtSecretKey(
            @Value("${app.jwt.secret}") String secret) {

        byte[] key = Base64.getDecoder().decode(secret);

        if (key.length < 32) {
            throw new IllegalArgumentException(
                    "JWT secret must be at least 32 bytes");
        }

        return new SecretKeySpec(key, "HmacSHA256");
    }

    @Bean
    public JwtEncoder jwtEncoder(SecretKey key) {
        return NimbusJwtEncoder.withSecretKey(key)
                .algorithm(MacAlgorithm.HS256)
                .build();
    }

    @Bean
    public JwtDecoder jwtDecoder(SecretKey key, AccountSessions sessions) {

        NimbusJwtDecoder decoder =
                NimbusJwtDecoder.withSecretKey(key)
                        .macAlgorithm(MacAlgorithm.HS256)
                        .build();

        decoder.setJwtValidator(
                new DelegatingOAuth2TokenValidator<>(JwtValidators.createDefaultWithIssuer("laylatrip"),
                        jwt -> {
                            try {
                                if (jwt.getExpiresAt() != null && jwt.getAudience().contains(AccountSessions.AUDIENCE)
                                        && sessions.valid(Long.parseLong(jwt.getSubject()),
                                                java.util.UUID.fromString(jwt.getClaimAsString("sid")))) {
                                    return OAuth2TokenValidatorResult.success();
                                }
                            } catch (IllegalArgumentException | NullPointerException ignored) {
                                // The subject identifies an internal user.
                            }
                            return OAuth2TokenValidatorResult.failure(
                                    new OAuth2Error("invalid_token", "Invalid token claims", null));
                        })
        );

        return decoder;
    }

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {

        JwtGrantedAuthoritiesConverter converter =
                new JwtGrantedAuthoritiesConverter();

        converter.setAuthoritiesClaimName("roles");
        converter.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter authenticationConverter =
                new JwtAuthenticationConverter();

        authenticationConverter
                .setJwtGrantedAuthoritiesConverter(converter);

        return authenticationConverter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtAuthenticationConverter converter, AccountSessions sessions, SharedRateWindows rateWindows,
            PrivilegedStepUp stepUp, @org.springframework.beans.factory.annotation.Qualifier("corsConfigurationSource")
            org.springframework.web.cors.CorsConfigurationSource corsConfigurationSource)
            throws Exception {

        http
            .cors(cors -> cors.configurationSource(corsConfigurationSource))
            .headers(headers -> {
                headers.contentSecurityPolicy(csp -> csp.policyDirectives("default-src 'none'; frame-ancestors 'none'; base-uri 'none'"));
                headers.referrerPolicy(policy -> policy.policy(org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy.NO_REFERRER));
            })
            .csrf(csrf -> csrf.disable())

            .sessionManagement(session -> session
                .sessionCreationPolicy(
                    SessionCreationPolicy.STATELESS))

            .authorizeHttpRequests(auth -> auth

                .dispatcherTypeMatchers(
                    DispatcherType.ERROR).permitAll()

                .requestMatchers(
                    "/api/docs/openapi", "/actuator/health", "/actuator/health/liveness", "/actuator/health/readiness").permitAll()

                .requestMatchers(HttpMethod.POST,
                    "/api/auth/register",
                    "/api/auth/login", "/api/auth/refresh", "/api/auth/oauth/google/callback", "/api/auth/password-reset/request",
                    "/api/auth/password-reset/confirm").permitAll()

                .requestMatchers(
                    "/api/auth/me", "/api/auth/logout", "/api/account/**", "/api/checkouts", "/api/checkouts/**").authenticated()

                .requestMatchers(HttpMethod.POST,
                    "/api/flights/search").authenticated()

                .requestMatchers(HttpMethod.POST,
                    "/api/flights/offers/*/revalidate")
                    .authenticated()

                .requestMatchers("/api/admin/audit-fixture").hasRole("ADMIN")
                .requestMatchers("/api/admin/**", "/api/staff/accept").authenticated()
                    .requestMatchers(HttpMethod.POST, "/api/hotels/prebook").authenticated()
                    .requestMatchers(HttpMethod.POST, "/api/hotels/search").authenticated()
.requestMatchers("/api/travelers", "/api/travelers/**").authenticated()
                .requestMatchers("/api/bookings", "/api/bookings/**").authenticated()
                .requestMatchers(HttpMethod.POST, "/api/flights/bookings", "/api/hotels/bookings", "/api/flights/bookings/price", "/api/hotels/bookings/price", "/api/hotels/prebook/reconcile").authenticated()
                .requestMatchers(HttpMethod.POST, "/api/payments/webhooks/sandbox").permitAll()
                .requestMatchers("/api/ask-layla/**", "/api/accessibility/**").authenticated()
                .anyRequest().denyAll()
            )

            .addFilterAfter(new ApiRateLimitFilter(rateWindows), BearerTokenAuthenticationFilter.class)
            .addFilterBefore(new PendingAccountFilter(sessions), org.springframework.security.web.access.intercept.AuthorizationFilter.class)
            .addFilterBefore(stepUp.filter(), org.springframework.security.web.access.intercept.AuthorizationFilter.class)
            .addFilterBefore(new BoundedApiBodyFilter(), org.springframework.security.web.access.intercept.AuthorizationFilter.class)
            .oauth2ResourceServer(oauth -> oauth
                .jwt(jwt -> jwt
                    .jwtAuthenticationConverter(converter))
            );

        return http.build();
    }
}