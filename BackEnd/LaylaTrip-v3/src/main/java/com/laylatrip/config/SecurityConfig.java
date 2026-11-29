package com.laylatrip.config;
import java.util.Base64;
import java.util.List;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.*;
@Configuration
public class SecurityConfig {
    @Bean PasswordEncoder passwordEncoder(){return new BCryptPasswordEncoder();}
    @Bean SecretKey jwtKey(@Value("${app.jwt.secret-base64}") String secretBase64) {
        byte[] raw=Base64.getDecoder().decode(secretBase64);
        if(raw.length<32) throw new IllegalArgumentException("JWT key requires at least 32 random bytes");
        return new SecretKeySpec(raw,"HmacSHA256");
    }
    @Bean JwtEncoder jwtEncoder(SecretKey key){return new NimbusJwtEncoder(new ImmutableSecret<>(key));}
    @Bean JwtDecoder jwtDecoder(SecretKey key, org.springframework.jdbc.core.JdbcTemplate db){
        NimbusJwtDecoder decoder=NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
        decoder.setJwtValidator(new org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator<>(JwtValidators.createDefaultWithIssuer("laylatrip-api"), jwt -> {
            try {
                Integer version=db.queryForObject("SELECT session_version FROM app_users WHERE id=?",Integer.class,java.util.UUID.fromString(jwt.getSubject()));
                Number claimed=jwt.getClaim("sv");
                if(version!=null && version==(claimed==null?0:claimed.intValue())) return org.springframework.security.oauth2.core.OAuth2TokenValidatorResult.success();
            } catch (RuntimeException ignored) { }
            return org.springframework.security.oauth2.core.OAuth2TokenValidatorResult.failure(new org.springframework.security.oauth2.core.OAuth2Error("invalid_token","Session expired",null));
        }));
        return decoder;
    }
    @Bean CorsConfigurationSource corsConfigurationSource(@Value("${app.cors.allowed-origins}") String allowedOrigins) {
        var config=new CorsConfiguration();
        config.setAllowedOrigins(List.of(allowedOrigins.split(",")));
        config.setAllowedMethods(List.of("GET","POST","PUT","PATCH","DELETE","OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization","Content-Type","Idempotency-Key","X-Verification-Code"));
        var source=new UrlBasedCorsConfigurationSource();source.registerCorsConfiguration("/**",config);
        return source;
    }
    @Bean SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http.headers(headers -> headers.referrerPolicy(policy -> policy.policy(org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN)))
           .csrf(csrf->csrf.disable())
           .cors(cors->{}).sessionManagement(session->session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
           .authorizeHttpRequests(auth->auth
             .requestMatchers(HttpMethod.POST,"/api/v1/auth/register","/api/v1/auth/login","/api/v1/auth/signin","/api/v1/auth/resend-otp","/api/v1/auth/verify-otp","/api/v1/auth/social","/api/v1/demo/session").permitAll()
             .requestMatchers("/actuator/health","/error","/","/index.html","/app.js","/a11y.js","/style.css","/live.js","/live.css","/travel.css","/js/**","/vendor/**","/images/**","/assets/**","/api/v1/content/**","/api/v1/cities/**","/api/v1/airports/**","/api/v1/hotels/**","/api/v1/flights/**","/api/v1/transfers/**","/api/v1/activities/**","/api/v1/cruises/**","/api/v1/packages/**","/api/v1/deals/**","/api/v1/destinations/**","/api/v1/live/status","/api/v1/pricing","/api/v1/live/flights/**","/api/v1/live/stays/**","/favicon.ico","/api/v1/catalog/**","/api/v1/assistant/chat","/api/v1/agent/interpret","/api/v1/auth/otp/**","/api/v1/auth/password-reset/**").permitAll()
             .anyRequest().authenticated())
           .oauth2ResourceServer(oauth->oauth.jwt(jwt->{})).build();
    }
}
