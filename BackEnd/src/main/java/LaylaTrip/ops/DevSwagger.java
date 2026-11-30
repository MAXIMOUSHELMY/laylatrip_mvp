package LaylaTrip.ops;

import org.springframework.context.annotation.*;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.bind.annotation.*;

@Configuration(proxyBeanMethods = false)
@Profile("dev & !test & !staging & !prod & !production")
class DevSwagger {
    @Bean
    @Order(1)
    SecurityFilterChain swaggerSecurity(HttpSecurity http) throws Exception {
        return http.securityMatcher("/swagger-ui.html", "/swagger-ui/bundle.js", "/swagger-ui/style.css",
                        "/swagger-ui/init.js", "/swagger-ui/openapi.json")
                .authorizeHttpRequests(auth -> auth.requestMatchers(org.springframework.http.HttpMethod.GET, "/**").permitAll()
                        .anyRequest().denyAll())
                .headers(headers -> headers
                        .contentSecurityPolicy(policy -> policy.policyDirectives(
                                "default-src 'none'; script-src 'self'; style-src 'self' 'unsafe-inline'; "
                                + "img-src 'self' data:; connect-src 'self'; frame-ancestors 'none'; base-uri 'none'"))
                        .referrerPolicy(policy -> policy.policy(
                                org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy.NO_REFERRER)))
                .build();
    }

    @RestController
    @Profile("dev & !test & !staging & !prod & !production")
    static class Pages {
        private static final String ASSETS = "META-INF/resources/webjars/swagger-ui/5.36.0/";

        @GetMapping(value = "/swagger-ui.html", produces = MediaType.TEXT_HTML_VALUE)
        Resource page() { return new ClassPathResource("swagger-dev/index.html"); }

        @GetMapping(value = "/swagger-ui/init.js", produces = "text/javascript")
        Resource init() { return new ClassPathResource("swagger-dev/init.js"); }

        @GetMapping(value = "/swagger-ui/bundle.js", produces = "text/javascript")
        Resource bundle() { return new ClassPathResource(ASSETS + "swagger-ui-bundle.js"); }

        @GetMapping(value = "/swagger-ui/style.css", produces = "text/css")
        Resource css() { return new ClassPathResource(ASSETS + "swagger-ui.css"); }

        @GetMapping(value = "/swagger-ui/openapi.json", produces = MediaType.APPLICATION_JSON_VALUE)
        Resource specification() { return new ClassPathResource("handover/openapi.json"); }
    }
}
