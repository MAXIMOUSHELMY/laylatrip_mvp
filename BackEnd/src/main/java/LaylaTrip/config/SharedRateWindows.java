package LaylaTrip.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.Base64;

@Component
class SharedRateWindows {
    private final JdbcTemplate jdbc;
    private final Clock clock;
    private final byte[] key;
    final boolean enabled;

    SharedRateWindows(JdbcTemplate jdbc,Clock clock,
                      @Value("${app.security.shared-rate-limit:false}") boolean enabled,
                      @Value("${app.security.rate-key:}") String key) {
        this.jdbc=jdbc;this.clock=clock;this.enabled=enabled;
        this.key=key.isBlank()?new byte[0]:Base64.getDecoder().decode(key);
        if (enabled&&this.key.length<32) throw new IllegalStateException("Shared rate limit requires a separate key");
    }

    boolean allow(String scope,int limit) {
        try {
            var mac=javax.crypto.Mac.getInstance("HmacSHA256");
            mac.init(new javax.crypto.spec.SecretKeySpec(key,"HmacSHA256"));
            return jdbc.update("""
                    INSERT INTO http_rate_windows(scope_digest,minute,hits) VALUES (?,?,1)
                    ON CONFLICT(scope_digest,minute) DO UPDATE SET hits=http_rate_windows.hits+1
                    WHERE http_rate_windows.hits<?
                    """,mac.doFinal(scope.getBytes(StandardCharsets.UTF_8)),minute(),limit)==1;
        } catch (java.security.GeneralSecurityException ex) { throw new IllegalStateException("Rate quota unavailable"); }
    }

    @Scheduled(fixedDelay=3600000)
    void prune() {
        if(enabled) jdbc.update("DELETE FROM http_rate_windows WHERE minute < ?",minute()-1440);
    }
    private long minute() { return clock.instant().getEpochSecond()/60; }
}
