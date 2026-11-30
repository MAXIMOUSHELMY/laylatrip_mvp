package LaylaTrip.booking.checkout;

import LaylaTrip.account.AccountTokens;
import LaylaTrip.notification.EmailOutbox;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.net.URI;
import java.time.*;
import java.util.*;

import static LaylaTrip.notification.EmailOutbox.timestamp;
import static LaylaTrip.booking.checkout.SandboxBookingProvider.Kind;

@Service
public class CheckoutReminders {
    private final JdbcTemplate jdbc;
    private final UnifiedBookingService booking;
    private final EmailOutbox emails;
    private final Clock clock;
    private final String resumeUrl;
    private final List<Long> delays;

    CheckoutReminders(JdbcTemplate jdbc, UnifiedBookingService booking, EmailOutbox emails, Clock clock,
            @Value("${app.checkout.resume-url:}") String resumeUrl,
            @Value("${app.checkout.reminder-minutes:30,1440}") String minutes) {
        this.jdbc = jdbc;
        this.booking = booking;
        this.emails = emails;
        this.clock = clock;
        if (!resumeUrl.isBlank()) {
            URI uri = URI.create(resumeUrl);
            if (!"https".equals(uri.getScheme()) || uri.getHost() == null || uri.getFragment() != null
                    || uri.getUserInfo() != null) throw new IllegalStateException("Invalid checkout resume URL");
        }
        this.resumeUrl = resumeUrl;
        delays = Arrays.stream(minutes.split(",")).map(String::trim).map(Long::valueOf).distinct().sorted().toList();
        if (delays.size() > 5 || delays.stream().anyMatch(value -> value < 1 || value > 10080)) {
            throw new IllegalStateException("Invalid checkout reminder schedule");
        }
    }

    record Checkout(UUID id, String kind, String reference, UUID prebook, BigDecimal amount, String currency) {}
    record Resume(UUID checkoutId, BigDecimal amount, String currency, boolean approvalRequired, String availability) {}
    private record Due(UUID id, long user, String email, String locale) {}

    Checkout start(long user, String kind, String reference, UUID prebook) {
        Kind type;
        try { type = Kind.valueOf(kind); }
        catch (IllegalArgumentException ex) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid checkout kind"); }
        var quote = booking.quote(user, type, reference, prebook);
        UUID id = UUID.randomUUID();
        int inserted = jdbc.update("""
                INSERT INTO checkout_sessions(id,user_id,kind,offer_reference,prebook_session,approved_amount,currency,created_at)
                VALUES (?,?,?,?,?,?,?,?) ON CONFLICT DO NOTHING
                """, id, user, kind, reference, prebook, quote.amount(), quote.currency(), timestamp(clock.instant()));
        if (inserted == 0) {
            return jdbc.query("""
                    SELECT id,approved_amount,currency FROM checkout_sessions WHERE user_id=? AND kind=? AND state='OPEN'
                        AND (offer_reference=? OR prebook_session=?)
                    """, (rs, row) -> new Checkout(rs.getObject(1, UUID.class), kind, reference, prebook,
                    rs.getBigDecimal(2), rs.getString(3)), user, kind, reference, prebook).stream()
                    .findFirst().orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Checkout changed"));
        }
        return new Checkout(id, kind, reference, prebook, quote.amount(), quote.currency());
    }

    Resume resume(long user, String token) {
        if (!token.matches("[A-Za-z0-9_-]{43}")) throw missing();
        byte[] digest = AccountTokens.digest(token);
        var checkout = jdbc.query("""
                SELECT c.id,c.kind,c.offer_reference,c.prebook_session,c.approved_amount,c.currency
                FROM checkout_sessions c JOIN users u ON u.id=c.user_id
                WHERE c.user_id=? AND c.state='OPEN' AND c.resume_digest=? AND c.resume_expires_at>?
                  AND u.checkout_reminders
                """, (rs, row) -> new Checkout(rs.getObject(1, UUID.class), rs.getString(2), rs.getString(3),
                rs.getObject(4, UUID.class), rs.getBigDecimal(5), rs.getString(6)),
                user, digest, timestamp(clock.instant())).stream().findFirst().orElseThrow(CheckoutReminders::missing);
        try {
            if ("HOTEL".equals(checkout.kind())) {
                return new Resume(checkout.id(), null, null, true, "NEW_SEARCH_AND_PREBOOK_REQUIRED");
            }
            var current = booking.quote(user, Kind.valueOf(checkout.kind()), checkout.reference(), checkout.prebook());
            boolean changed = !checkout.currency().equals(current.currency()) || checkout.amount().compareTo(current.amount()) != 0;
            return new Resume(checkout.id(), current.amount(), current.currency(), changed, "RECHECKED_NOT_GUARANTEED");
        } catch (ResponseStatusException ex) {
            if (ex.getStatusCode() == HttpStatus.GONE) return new Resume(checkout.id(), null, null, true, "NEW_SEARCH_REQUIRED");
            throw ex;
        }
    }

    void cancel(long user, UUID id) {
        if (jdbc.update("""
                UPDATE checkout_sessions SET state='CANCELED',resume_digest=NULL,resume_expires_at=NULL
                WHERE user_id=? AND id=? AND state='OPEN'
                """, user, id) == 0) throw missing();
    }

    @Transactional
    void unsubscribe(long user) {
        jdbc.update("UPDATE users SET checkout_reminders=false WHERE id=?", user);
        jdbc.update("UPDATE checkout_sessions SET resume_digest=NULL,resume_expires_at=NULL WHERE user_id=?", user);
        jdbc.update("""
                UPDATE email_outbox SET state='EXPIRED',payload=''::bytea
                WHERE state IN ('PENDING','SENDING') AND checkout_id IN
                    (SELECT id FROM checkout_sessions WHERE user_id=?)
                """, user);
    }

    @Scheduled(fixedDelayString = "${app.checkout.poll-ms:60000}")
    @Transactional
    public void schedule() {
        if (resumeUrl.isBlank() || !emails.configured() || !Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT pg_try_advisory_xact_lock(553933724)", Boolean.class))) return;
        Instant now = clock.instant();
        for (long delay : delays) {
            var items = jdbc.query("""
                    SELECT c.id,c.user_id,u.email,u.locale FROM checkout_sessions c JOIN users u ON u.id=c.user_id
                    WHERE c.state='OPEN' AND u.checkout_reminders AND u.email_verified_at IS NOT NULL
                      AND c.created_at<=? AND c.created_at>?
                      AND NOT EXISTS (SELECT 1 FROM email_outbox o WHERE o.dedupe_key='checkout:'||c.id||':'||?
                          OR (o.checkout_id=c.id AND o.state IN ('PENDING','SENDING')))
                    ORDER BY c.created_at,c.id LIMIT 25 FOR UPDATE OF c SKIP LOCKED
                    """, (rs, row) -> new Due(rs.getObject(1, UUID.class), rs.getLong(2), rs.getString(3), rs.getString(4)),
                    timestamp(now.minusSeconds(delay * 60)), timestamp(now.minus(Duration.ofDays(8))), delay);
            for (var item : items) {
                if (Boolean.TRUE.equals(jdbc.queryForObject("""
                        SELECT EXISTS(SELECT 1 FROM email_outbox o JOIN checkout_sessions c ON c.id=o.checkout_id
                            WHERE c.user_id=? AND o.created_at>?)
                        """, Boolean.class, item.user(), timestamp(now.minusSeconds(1800))))) continue;
                String token = AccountTokens.token();
                Instant expires = now.plus(Duration.ofHours(48));
                jdbc.update("UPDATE checkout_sessions SET resume_digest=?,resume_expires_at=? WHERE id=?",
                        AccountTokens.digest(token), timestamp(expires), item.id());
                String dedupe = "checkout:" + item.id() + ":" + delay;
                emails.enqueue(dedupe, "CHECKOUT", item.email(), item.locale(), resumeUrl + "#" + token, expires, null);
                jdbc.update("UPDATE email_outbox SET checkout_id=? WHERE dedupe_key=?", item.id(), dedupe);
            }
        }
    }

    private static ResponseStatusException missing() { return new ResponseStatusException(HttpStatus.NOT_FOUND, "Checkout unavailable"); }
}
