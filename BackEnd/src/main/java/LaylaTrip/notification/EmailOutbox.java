package LaylaTrip.notification;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.*;
import java.util.*;

@Service
public class EmailOutbox {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(EmailOutbox.class);
    private static final byte[] EMPTY = new byte[0];
    private final JdbcTemplate jdbc;
    private final Clock clock;
    private final ObjectMapper json;
    private final SecretKeySpec key;
    private final ObjectProvider<EmailService> sender;
    private final SecureRandom random = new SecureRandom();

    public EmailOutbox(JdbcTemplate jdbc, Clock clock, ObjectMapper json, ObjectProvider<EmailService> sender,
            @Value("${app.email.outbox-key:}") String encoded) {
        this.jdbc = jdbc;
        this.clock = clock;
        this.json = json;
        this.sender = sender;
        byte[] bytes = encoded.isBlank() ? EMPTY : Base64.getDecoder().decode(encoded);
        if (bytes.length != 0 && bytes.length != 32) throw new IllegalStateException("Invalid outbox key");
        this.key = bytes.length == 0 ? null : new SecretKeySpec(bytes, "AES");
    }

    record Payload(String recipient, String language, String detail) {}
    record Delivery(UUID id, String template, byte[] encrypted, int attempts, UUID lease) {}

    public boolean configured() { return key != null && sender.getIfAvailable() != null; }

    public void enqueue(String dedupe, String template, String recipient, String language, String detail,
            Instant expires, UUID otp) {
        if (!configured()) return;
        EmailTemplates.Template.valueOf(template);
        UUID id = UUID.randomUUID();
        byte[] payload = crypt(id, json.writeValueAsBytes(new Payload(recipient, language, detail)), true);
        jdbc.update("""
                INSERT INTO email_outbox(id,dedupe_key,payload,template,available_at,created_at,expires_at,otp_id)
                VALUES (?,?,?,?,?,?,?,?) ON CONFLICT(dedupe_key) DO NOTHING
                """, id, dedupe, payload, template, timestamp(clock.instant()), timestamp(clock.instant()), timestamp(expires), otp);
        log.info("email enqueued id={} template={}", id, template);
    }

    @Scheduled(fixedDelayString = "${app.email.poll-ms:2000}")
    public void deliver() {
        if (!configured()) return;
        Instant now = clock.instant();
        jdbc.update("""
                UPDATE email_outbox SET state='EXPIRED',payload=?,lease_id=NULL WHERE id IN (
                    SELECT e.id FROM email_outbox e WHERE e.state IN ('PENDING','SENDING')
                    AND (e.expires_at <= ? OR EXISTS(SELECT 1 FROM otp_challenges o
                     WHERE o.id=e.otp_id AND (o.consumed OR o.attempts>=3))
                     OR EXISTS(SELECT 1 FROM checkout_sessions c JOIN users u ON u.id=c.user_id
                        WHERE c.id=e.checkout_id AND (c.state<>'OPEN' OR NOT u.checkout_reminders))
                     OR EXISTS(SELECT 1 FROM bookings b WHERE b.id=e.business_booking_id AND b.status<>'CONFIRMED'))
                    ORDER BY e.available_at,e.id LIMIT 200 FOR UPDATE OF e SKIP LOCKED)
                """, EMPTY, timestamp(now));
        for (int batch = 0; batch < 20; batch++) {
        UUID lease = UUID.randomUUID();
        var queue = jdbc.query("""
                UPDATE email_outbox SET state='SENDING', attempts=attempts+1, available_at=?,lease_id=?
                WHERE id=(SELECT id FROM email_outbox WHERE state IN ('PENDING','SENDING') AND available_at<=?
                    AND (expires_at IS NULL OR expires_at>?) ORDER BY (template IN ('VERIFY','RESET','OTP')) DESC, available_at LIMIT 1 FOR UPDATE SKIP LOCKED)
                RETURNING id,template,payload,attempts,lease_id
                """, (rs, row) -> new Delivery(rs.getObject(1, UUID.class), rs.getString(2), rs.getBytes(3),
                rs.getInt(4), rs.getObject(5, UUID.class)), timestamp(now.plusSeconds(120)), lease,
                timestamp(now), timestamp(now));
        if (queue.isEmpty()) break;
        Delivery item = queue.getFirst();
        try {
            boolean open = Boolean.TRUE.equals(jdbc.queryForObject("""
                    SELECT EXISTS(SELECT 1 FROM email_outbox e WHERE e.id=? AND e.lease_id=? AND e.state='SENDING'
                        AND (e.expires_at IS NULL OR e.expires_at>?)
                        AND NOT EXISTS(SELECT 1 FROM otp_challenges o WHERE o.id=e.otp_id AND (o.consumed OR o.attempts>=3))
                        AND NOT EXISTS(SELECT 1 FROM checkout_sessions c JOIN users u ON u.id=c.user_id
                            WHERE c.id=e.checkout_id AND (c.state<>'OPEN' OR NOT u.checkout_reminders))
                        AND NOT EXISTS(SELECT 1 FROM bookings b WHERE b.id=e.business_booking_id AND b.status<>'CONFIRMED'))
                    """, Boolean.class, item.id(), item.lease(), timestamp(clock.instant())));
            if (!open) continue;
            var payload = json.readValue(crypt(item.id(), item.encrypted(), false), Payload.class);
            var email = EmailTemplates.render(item.template(), payload.language(), payload.detail());
            sender.getObject().send(payload.recipient(), email.subject(), email.html(), item.id().toString());
            log.info("email sent id={} template={} attempts={}", item.id(), item.template(), item.attempts());
            finish(item, "SENT", EMPTY);
        } catch (Exception failure) {
            log.warn("email delivery failed id={} template={} attempts={} error={}: {}",
                    item.id(), item.template(), item.attempts(),
                    failure.getClass().getSimpleName(), failure.getMessage());
            finish(item, item.attempts() >= 5 ? "FAILED" : "PENDING",
                    item.attempts() >= 5 ? EMPTY : item.encrypted());
        }
        }
    }

    private void finish(Delivery item, String state, byte[] payload) {
        jdbc.update("""
                UPDATE email_outbox SET state=?,payload=?,lease_id=NULL,available_at=?
                WHERE id=? AND state='SENDING' AND lease_id=?
                """, state, payload, timestamp(clock.instant().plusSeconds(1L << item.attempts())), item.id(), item.lease());
    }

    private byte[] crypt(UUID id, byte[] value, boolean encrypt) {
        try {
            byte[] nonce = new byte[12];
            var cipher = Cipher.getInstance("AES/GCM/NoPadding");
            if (encrypt) random.nextBytes(nonce);
            else System.arraycopy(value, 0, nonce, 0, nonce.length);
            cipher.init(encrypt ? Cipher.ENCRYPT_MODE : Cipher.DECRYPT_MODE, key, new GCMParameterSpec(128, nonce));
            cipher.updateAAD(id.toString().getBytes(StandardCharsets.US_ASCII));
            if (!encrypt) return cipher.doFinal(value, nonce.length, value.length - nonce.length);
            byte[] output = cipher.doFinal(value);
            return ByteBuffer.allocate(nonce.length + output.length).put(nonce).put(output).array();
        } catch (java.security.GeneralSecurityException ex) {
            throw new IllegalStateException("Email payload could not be authenticated");
        }
    }

    public static OffsetDateTime timestamp(Instant value) {
        return value == null ? null : value.atOffset(ZoneOffset.UTC);
    }
}
