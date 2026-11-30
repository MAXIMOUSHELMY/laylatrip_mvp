package LaylaTrip.account;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.util.UUID;

import static LaylaTrip.notification.EmailOutbox.timestamp;

@Service
public class AccountSessions {
    public static final String AUDIENCE = "laylatrip-backend";
    private final JdbcTemplate jdbc;
    private final Clock clock;

    public AccountSessions(JdbcTemplate jdbc, Clock clock) {
        this.jdbc = jdbc;
        this.clock = clock;
    }

    public record Session(UUID id, long user, String refreshToken) {
        @Override public String toString() { return "Session[redacted]"; }
    }

    @Transactional
    public Session open(long user) {
        jdbc.queryForObject("SELECT id FROM users WHERE id=? FOR UPDATE", Long.class, user);
        UUID id = UUID.randomUUID();
        jdbc.update("INSERT INTO account_sessions(id,user_id,expires_at) VALUES (?,?,?)",
                id, user, timestamp(clock.instant().plus(Duration.ofDays(30))));
        return next(id, user);
    }

    private Session next(UUID id, long user) {
        String token = AccountTokens.token();
        jdbc.update("INSERT INTO account_refresh_tokens(digest,session_id) VALUES (?,?)", AccountTokens.digest(token), id);
        return new Session(id, user, token);
    }

    @Transactional
    public Session rotate(String token) {
        if (token == null || !token.matches("[A-Za-z0-9_-]{43}")) return null;
        byte[] digest = AccountTokens.digest(token);
        var sessions = jdbc.query("""
                SELECT s.id,s.user_id FROM account_refresh_tokens t JOIN account_sessions s ON s.id=t.session_id
                WHERE t.digest=? AND s.revoked_at IS NULL AND s.expires_at>? FOR UPDATE OF s
                """, (rs, row) -> new Session(rs.getObject(1, UUID.class), rs.getLong(2), null), digest, timestamp(clock.instant()));
        if (sessions.isEmpty()) return null;
        var current = sessions.getFirst();
        if (jdbc.update("UPDATE account_refresh_tokens SET used_at=? WHERE digest=? AND used_at IS NULL",
                timestamp(clock.instant()), digest) == 0) {
            revoke(current.user(), current.id());
            event(current.user(), "REFRESH_REUSE");
            return null;
        }
        return next(current.id(), current.user());
    }

    public boolean valid(long user, UUID session) {
        return Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS(SELECT 1 FROM account_sessions s JOIN users u ON u.id=s.user_id
                    WHERE s.id=? AND s.user_id=? AND s.expires_at>? AND s.revoked_at IS NULL
                    AND u.account_state NOT IN ('DEACTIVATED','SUSPENDED'))
                """, Boolean.class, session, user, timestamp(clock.instant())));
    }

    public String state(long user) {
        return jdbc.query("SELECT account_state FROM users WHERE id=?", (rs, row) -> rs.getString(1), user)
                .stream().findFirst().orElse("DEACTIVATED");
    }

    public void revoke(long user, UUID session) {
        jdbc.update("UPDATE account_sessions SET revoked_at=? WHERE user_id=? AND id=? AND revoked_at IS NULL",
                timestamp(clock.instant()), user, session);
    }

    public void revokeAll(long user) {
        jdbc.update("UPDATE account_sessions SET revoked_at=? WHERE user_id=? AND revoked_at IS NULL",
                timestamp(clock.instant()), user);
    }

    public void event(long user, String name) {
        jdbc.update("INSERT INTO account_security_events(user_id,event_type,created_at) VALUES (?,?,?)",
                user, name, timestamp(clock.instant()));
    }
}
