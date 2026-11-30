package LaylaTrip.ops;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class RetentionSweep {
    private static final org.slf4j.Logger LOG=org.slf4j.LoggerFactory.getLogger(RetentionSweep.class);
    private final JdbcTemplate jdbc;
    private final boolean enabled;

    RetentionSweep(JdbcTemplate jdbc,@Value("${app.ops.retention-enabled:false}") boolean enabled) {
        this.jdbc=jdbc;
        this.enabled=enabled;
    }

    @Scheduled(fixedDelayString="${app.ops.retention-ms:60000}",initialDelayString="${app.ops.retention-ms:60000}")
    void scheduled() { if (enabled) sweep(); }

    public void sweep() {
        int sessions=jdbc.update("""
                DELETE FROM account_sessions WHERE id IN (
                    SELECT id FROM account_sessions WHERE expires_at<CURRENT_TIMESTAMP-INTERVAL '1 day'
                    ORDER BY expires_at,id LIMIT 200 FOR UPDATE SKIP LOCKED)
                """);
        int confirmations=jdbc.update("""
                DELETE FROM ai_action_confirmations WHERE id IN (
                    SELECT id FROM ai_action_confirmations WHERE expires_at<CURRENT_TIMESTAMP-INTERVAL '7 days'
                    ORDER BY expires_at,id LIMIT 200 FOR UPDATE SKIP LOCKED)
                """);
        int history=jdbc.update("""
                DELETE FROM chat_messages WHERE id IN (
                    SELECT m.id FROM chat_messages m JOIN ai_conversations c ON c.id=m.conversation_id
                    WHERE m.created_at<LOCALTIMESTAMP-INTERVAL '90 days'
                        AND (c.lease_until IS NULL OR c.lease_until<CURRENT_TIMESTAMP)
                    ORDER BY m.created_at,m.id LIMIT 200 FOR UPDATE OF c,m SKIP LOCKED)
                """);
        int otp=jdbc.update("""
                DELETE FROM otp_challenges WHERE id IN (
                    SELECT o.id FROM otp_challenges o WHERE o.expires_at<CURRENT_TIMESTAMP-INTERVAL '30 days'
                        AND NOT EXISTS(SELECT 1 FROM email_outbox e WHERE e.otp_id=o.id AND e.state IN ('PENDING','SENDING'))
                    ORDER BY o.expires_at,o.id LIMIT 200 FOR UPDATE OF o SKIP LOCKED)
                """);
        int flights=jdbc.update("""
                DELETE FROM flight_offers WHERE id IN (
                    SELECT f.id FROM flight_offers f WHERE f.expires_at<LOCALTIMESTAMP-INTERVAL '7 days'
                        AND NOT EXISTS(SELECT 1 FROM flight_bookings b WHERE b.flight_offer_id=f.id)
                        AND NOT EXISTS(SELECT 1 FROM checkout_sessions c WHERE c.kind='FLIGHT' AND c.state='OPEN'
                            AND length(c.offer_reference)<=255 AND c.offer_reference=f.provider_offer_reference)
                    ORDER BY f.expires_at,f.id LIMIT 200 FOR UPDATE OF f SKIP LOCKED)
                """);
        int hotels=jdbc.update("""
                DELETE FROM hotel_offers WHERE id IN (
                    SELECT h.id FROM hotel_offers h WHERE h.expires_at<LOCALTIMESTAMP-INTERVAL '7 days'
                        AND NOT EXISTS(SELECT 1 FROM hotel_bookings b WHERE b.hotel_offer_id=h.id)
                        AND NOT EXISTS(SELECT 1 FROM hotel_prebook_sessions s WHERE s.hotel_offer_id=h.id)
                        AND NOT EXISTS(SELECT 1 FROM hotel_prebook_attempts a WHERE a.user_id=h.user_id
                            AND a.provider_id=h.provider_id AND a.reference_hash=sha256(convert_to(h.provider_offer_reference,'UTF8')))
                    ORDER BY h.expires_at,h.id LIMIT 200 FOR UPDATE OF h SKIP LOCKED)
                """);
        if(sessions+confirmations+history+otp+flights+hotels>0)
            LOG.info("operational_retention expired_sessions={} confirmations={} messages={} otp={} flights={} hotels={}",
                    sessions,confirmations,history,otp,flights,hotels);
    }
}
