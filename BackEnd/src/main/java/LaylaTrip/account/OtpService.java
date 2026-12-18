package LaylaTrip.account;

import LaylaTrip.notification.EmailOutbox;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.*;
import java.util.*;

import static LaylaTrip.notification.EmailOutbox.timestamp;

@Service
public class OtpService {
    public static final long EXPIRY_SECONDS = 600;
    public enum Purpose { ACTIVATE, RESET, EMAIL_CHANGE }
    private final JdbcTemplate jdbc;
    private final Clock clock;
    private final SecretKeySpec key;
    private final EmailOutbox outbox;
    private final SecureRandom random = new SecureRandom();

    OtpService(JdbcTemplate jdbc, Clock clock, EmailOutbox outbox,
            @Value("${app.otp.hmac-key:}") String encoded) {
        this.jdbc = jdbc;
        this.clock = clock;
        this.outbox = outbox;
        byte[] bytes = encoded.isBlank() ? new byte[0] : Base64.getDecoder().decode(encoded);
        if (bytes.length > 0 && bytes.length < 32) throw new IllegalStateException("Invalid OTP key configuration");
        key = bytes.length == 0 ? null : new SecretKeySpec(bytes, "HmacSHA256");
    }

    public void issue(Long user, Purpose purpose, String recipient, String locale, String address) {
        issue(user, purpose, recipient, locale, address, null);
    }

    void issue(Long user, Purpose purpose, String recipient, String locale, String address, String expectedPasswordHash) {
        if (key == null || !outbox.configured()) return;
        Instant now = clock.instant().truncatedTo(java.time.temporal.ChronoUnit.MICROS);
        long window = now.getEpochSecond() / 900 * 900;
        // Acquire scopes in the same order on every issuance. Unknown recipients consume quota too.
        if (!allow("ip:" + address, window, 12) || !allow("recipient:" + recipient, window, 4)
                || (user != null && !allow("account:" + user, window, 4)) || user == null) return;
        var current = jdbc.query("""
                SELECT email,account_state,password_hash FROM users WHERE id=? FOR UPDATE
                """, (rs, row) -> new String[]{rs.getString(1), rs.getString(2), rs.getString(3)}, user);
        if (current.isEmpty() || Set.of("DEACTIVATED","SUSPENDED").contains(current.getFirst()[1])
                || (expectedPasswordHash != null && !expectedPasswordHash.equals(current.getFirst()[2]))
                || (purpose != Purpose.EMAIL_CHANGE && !recipient.equals(current.getFirst()[0]))) return;
        if (incorrectAttempts(user, purpose, now) >= 3) return;
        if (Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS(SELECT 1 FROM otp_challenges WHERE user_id=? AND purpose=? AND created_at>?)
                """, Boolean.class, user, purpose.name(), timestamp(now.minusSeconds(30))))) return;
        jdbc.update("UPDATE otp_challenges SET consumed=true WHERE user_id=? AND purpose=? AND NOT consumed",
                user, purpose.name());
        UUID id = UUID.randomUUID();
        String code = formatCode(random.nextInt(10_000_000));
        jdbc.update("""
                INSERT INTO otp_challenges(id,user_id,purpose,recipient,digest,created_at,expires_at)
                VALUES (?,?,?,?,?,?,?)
                """, id, user, purpose.name(), recipient, digest(binding(id, user, purpose, recipient, code)),
                timestamp(now), timestamp(now.plusSeconds(EXPIRY_SECONDS)));
        String template = switch (purpose) { case ACTIVATE -> "VERIFY"; case RESET -> "RESET"; case EMAIL_CHANGE -> "OTP"; };
        outbox.enqueue("otp:" + id, template, recipient, locale, code, now.plusSeconds(EXPIRY_SECONDS), id);
    }

    private boolean allow(String dimension, long window, int limit) {
        String scope = HexFormat.of().formatHex(digest("rate\n" + dimension));
        int changed = jdbc.update("""
                INSERT INTO notification_rate_windows(scope,window_start,count) VALUES (?,?,1)
                ON CONFLICT(scope,window_start) DO UPDATE SET count=notification_rate_windows.count+1
                WHERE notification_rate_windows.count<?
                """, scope, window, limit);
        return changed == 1;
    }

    boolean consume(long user, Purpose purpose, String recipient, String code) {
        if (key == null || !code.matches("[0-9]{7}")) return false;
        return jdbc.query("""
                SELECT id,digest,expires_at,attempts FROM otp_challenges
                WHERE user_id=? AND purpose=? AND recipient=? AND NOT consumed FOR UPDATE
                """, (rs, row) -> {
            UUID id = rs.getObject(1, UUID.class);
            boolean matches = MessageDigest.isEqual(rs.getBytes(2), digest(binding(id, user, purpose, recipient, code)));
            if (rs.getInt(4) >= 3 || incorrectAttempts(user, purpose, clock.instant()) >= 3 || !rs.getObject(3, OffsetDateTime.class).toInstant().isAfter(clock.instant())) return false;
            if (!matches) {
                jdbc.update("UPDATE otp_challenges SET attempts=attempts+1 WHERE id=?", id);
                return false;
            }
            jdbc.update("UPDATE otp_challenges SET consumed=true WHERE id=?", id);
            return true;
        }, user, purpose.name(), recipient).stream().findFirst().orElse(false);
    }

    private int incorrectAttempts(long user, Purpose purpose, Instant now) {
        return jdbc.queryForObject("""
                SELECT COALESCE(SUM(attempts),0)::int FROM otp_challenges
                WHERE user_id=? AND purpose=? AND created_at>?
                """, Integer.class, user, purpose.name(), timestamp(now.minusSeconds(900)));
    }

    static String formatCode(int value) { return String.format(Locale.ROOT, "%07d", value); }

    private static String binding(UUID id, long user, Purpose purpose, String recipient, String code) {
        return id + "\n" + user + "\n" + purpose + "\n" + recipient + "\n" + code;
    }

    private byte[] digest(String value) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(key);
            return mac.doFinal(value.getBytes(StandardCharsets.UTF_8));
        } catch (java.security.GeneralSecurityException ex) {
            throw new IllegalStateException("OTP protection unavailable");
        }
    }
}
