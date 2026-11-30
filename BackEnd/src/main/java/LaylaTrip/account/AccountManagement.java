package LaylaTrip.account;

import LaylaTrip.notification.EmailOutbox;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.time.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

import static LaylaTrip.notification.EmailOutbox.timestamp;
import static LaylaTrip.account.OtpService.Purpose;

@Service
class AccountManagement {
    private final JdbcTemplate jdbc;
    private final Clock clock;
    private final PasswordEncoder passwords;
    private final AccountSessions sessions;
    private final OtpService otp;
    private final EmailOutbox emails;
    private final String dummy;

    AccountManagement(JdbcTemplate jdbc, Clock clock, PasswordEncoder passwords, AccountSessions sessions,
            OtpService otp, EmailOutbox emails) {
        this.jdbc = jdbc;
        this.clock = clock;
        this.passwords = passwords;
        this.sessions = sessions;
        this.otp = otp;
        this.emails = emails;
        this.dummy = passwords.encode(AccountTokens.token());
    }

    record Profile(long id, String name, String email, String phone, String locale, String state,
                   boolean emailVerified, boolean checkoutReminders) {}
    private record Credentials(String password, String email) {}
    record Event(String type, OffsetDateTime time) {}

    Profile profile(long id) {
        return jdbc.query("""
                SELECT id,full_name,email,phone,locale,account_state,email_verified_at,checkout_reminders
                FROM users WHERE id=?
                """, (rs, row) -> new Profile(rs.getLong(1), rs.getString(2), rs.getString(3),
                rs.getString(4), rs.getString(5), rs.getString(6), rs.getObject(7) != null, rs.getBoolean(8)),
                id).stream().findFirst().orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @Transactional
    Profile profile(long id, String name, String phone, String locale, boolean reminders) {
        jdbc.update("UPDATE users SET full_name=?,phone=?,locale=?,checkout_reminders=? WHERE id=?",
                name.trim(), phone, locale, reminders, id);
        if (!reminders) revokeCheckoutLinks(id);
        return profile(id);
    }

    List<Event> history(long id) {
        return jdbc.query("SELECT event_type,created_at FROM account_security_events WHERE user_id=? ORDER BY id DESC LIMIT 50",
                (rs, row) -> new Event(rs.getString(1), rs.getObject(2, OffsetDateTime.class)), id);
    }

    @Transactional
    void issueActivation(long user, String ip) {
        Profile p = profile(user);
        if (!p.emailVerified()) otp.issue(user, Purpose.ACTIVATE, p.email(), p.locale(), ip);
    }

    @Transactional
    boolean activate(long user, String code) {
        lock(user);
        Profile p = profile(user);
        if (p.emailVerified() || !otp.consume(user, Purpose.ACTIVATE, p.email(), code)) return false;
        jdbc.update("UPDATE users SET email_verified_at=?,account_state='ACTIVE' WHERE id=?", timestamp(clock.instant()), user);
        emails.enqueue("welcome:" + user, "WELCOME", p.email(), p.locale(), "", null, null);
        sessions.event(user, "EMAIL_VERIFIED");
        return true;
    }

    @Transactional
    void issueReset(String email, String ip) {
        String normalized = normalize(email);
        Long user = userByEmail(normalized);
        String locale = user == null ? "en" : profile(user).locale();
        otp.issue(user, Purpose.RESET, normalized, locale, ip);
    }

    @Transactional
    boolean reset(String email, String code, String password) {
        validatePassword(password);
        String normalized = normalize(email);
        Long user = userByEmail(normalized);
        if (user == null) return false;
        lock(user);
        if (!profile(user).email().equals(normalized) || !otp.consume(user, Purpose.RESET, normalized, code)) return false;
        setPassword(user, password, "PASSWORD_RESET");
        return true;
    }

    @Transactional
    void password(long user, String current, String replacement) {
        validatePassword(replacement);
        authenticate(user, current);
        setPassword(user, replacement, "PASSWORD_CHANGED");
    }

    private void setPassword(long user, String replacement, String event) {
        jdbc.update("UPDATE users SET password_hash=?,updated_at=LOCALTIMESTAMP WHERE id=?", passwords.encode(replacement), user);
        jdbc.update("UPDATE otp_challenges SET consumed=true WHERE user_id=? AND NOT consumed", user);
        sessions.revokeAll(user);
        sessions.event(user, event);
        Profile p = profile(user);
        emails.enqueue(event + ":" + UUID.randomUUID(), "PASSWORD_CHANGED", p.email(), p.locale(), "", null, null);
    }

    @Transactional
    void issueEmailChange(long user, String currentPassword, String replacement, String ip) {
        // Read without holding the user lock while allocating OTP rate scopes.
        Credentials credentials = jdbc.queryForObject("SELECT password_hash,email FROM users WHERE id=?",
                (rs, row) -> new Credentials(rs.getString(1), rs.getString(2)), user);
        if (!matches(currentPassword, credentials)) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        String normalized = normalize(replacement);
        if (userByEmail(normalized) == null) {
            otp.issue(user, Purpose.EMAIL_CHANGE, normalized, profile(user).locale(), ip, credentials.password());
        }
    }

    @Transactional
    boolean changeEmail(long user, String replacement, String code) {
        lock(user);
        String normalized = normalize(replacement);
        if (!otp.consume(user, Purpose.EMAIL_CHANGE, normalized, code) || Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT EXISTS(SELECT 1 FROM users WHERE email=?)", Boolean.class, normalized))) return false;
        jdbc.update("UPDATE users SET email=?,email_verified_at=?,account_state='ACTIVE' WHERE id=?",
                normalized, timestamp(clock.instant()), user);
        jdbc.update("UPDATE otp_challenges SET consumed=true WHERE user_id=? AND NOT consumed", user);
        sessions.revokeAll(user);
        revokeCheckoutLinks(user);
        sessions.event(user, "EMAIL_CHANGED");
        return true;
    }

    @Transactional
    void deactivate(long user, String password) {
        authenticate(user, password);
        if (Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM staff_members WHERE user_id=? AND active)",
                Boolean.class, user))) throw new ResponseStatusException(HttpStatus.CONFLICT, "Active staff must be offboarded first");
        jdbc.update("UPDATE users SET account_state='DEACTIVATED',checkout_reminders=false WHERE id=?", user);
        jdbc.update("UPDATE otp_challenges SET consumed=true WHERE user_id=? AND NOT consumed", user);
        sessions.revokeAll(user);
        revokeCheckoutLinks(user);
        sessions.event(user, "ACCOUNT_DEACTIVATED");
    }

    private void revokeCheckoutLinks(long user) {
        jdbc.update("UPDATE checkout_sessions SET resume_digest=NULL,resume_expires_at=NULL WHERE user_id=?", user);
        jdbc.update("""
                UPDATE email_outbox SET state='EXPIRED',payload=''::bytea
                WHERE state IN ('PENDING','SENDING') AND checkout_id IN (
                    SELECT id FROM checkout_sessions WHERE user_id=?
                )
                """, user);
    }

    private void authenticate(long user, String password) {
        Credentials found = jdbc.queryForObject("SELECT password_hash,email FROM users WHERE id=? FOR UPDATE",
                (rs, row) -> new Credentials(rs.getString(1), rs.getString(2)), user);
        if (!matches(password, found)) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
    }

    private boolean matches(String password, Credentials found) {
        return password.getBytes(StandardCharsets.UTF_8).length <= 72
                && passwords.matches(password, found == null ? dummy : found.password());
    }

    private void lock(long user) {
        if (jdbc.query("SELECT id FROM users WHERE id=? AND account_state NOT IN ('DEACTIVATED','SUSPENDED') FOR UPDATE",
                (rs, row) -> rs.getLong(1), user).isEmpty()) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
    }

    private Long userByEmail(String email) {
        return jdbc.query("SELECT id FROM users WHERE email=? AND account_state NOT IN ('DEACTIVATED','SUSPENDED')",
                (rs, row) -> rs.getLong(1), email).stream().findFirst().orElse(null);
    }

    private static String normalize(String email) { return email.trim().toLowerCase(Locale.ROOT); }

    private static void validatePassword(String password) {
        if (password.isBlank() || password.length() < 8 || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid password");
        }
    }
}
