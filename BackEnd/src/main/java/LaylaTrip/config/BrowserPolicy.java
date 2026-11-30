package LaylaTrip.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.web.cors.*;

import java.net.URI;
import java.util.*;

@Configuration
class BrowserPolicy {
    @Bean
    CorsConfigurationSource corsConfigurationSource(@Value("${app.security.cors-origins:}") String setting) {
        var config=new CorsConfiguration();
        config.setAllowedOrigins(Arrays.stream(setting.split(",")).map(String::trim).filter(it->!it.isEmpty())
                .map(BrowserPolicy::origin).toList());
        config.setAllowedMethods(List.of("GET","HEAD","POST","PUT","PATCH","DELETE","OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization","Content-Type","Idempotency-Key","X-Layla-Step-Up"));
        config.setExposedHeaders(List.of("Retry-After"));
        config.setAllowCredentials(false);
        config.setMaxAge(300L);
        var source=new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**",config);
        return source;
    }

    private static String origin(String value) {
        URI uri=URI.create(value);
        boolean secure="https".equals(uri.getScheme());
        boolean loopback="http".equals(uri.getScheme())&&Set.of("localhost","127.0.0.1").contains(String.valueOf(uri.getHost()));
        if((!secure&&!loopback)||uri.getHost()==null||uri.getUserInfo()!=null||uri.getQuery()!=null
                ||uri.getFragment()!=null||!uri.getPath().isEmpty())
            throw new IllegalStateException("Invalid exact CORS origin");
        return value;
    }
}
