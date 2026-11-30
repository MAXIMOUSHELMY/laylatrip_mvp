package LaylaTrip.ops;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
class OperationalSignals {
    private static final org.slf4j.Logger LOG=org.slf4j.LoggerFactory.getLogger(OperationalSignals.class);
    private final JdbcTemplate jdbc;
    OperationalSignals(JdbcTemplate jdbc) { this.jdbc=jdbc; }

    @Scheduled(fixedDelayString="${app.ops.signals-ms:60000}")
    void observe() {
        var signals=jdbc.queryForMap("""
                SELECT
                  (SELECT count(*) FROM provider_booking_attempts
                    WHERE status IN ('PENDING','UNKNOWN') AND requested_at<LOCALTIMESTAMP-INTERVAL '15 minutes') AS pending_provider,
                  (SELECT count(*) FROM hotel_prebook_attempts
                    WHERE status IN ('PENDING','UNKNOWN') AND created_at<CURRENT_TIMESTAMP-INTERVAL '15 minutes') AS pending_prebook,
                  (SELECT count(*) FROM payments
                    WHERE gateway='SANDBOX_SIMULATED' AND status='SIMULATED_UNKNOWN') AS unknown_payment,
                  (SELECT count(*) FROM email_outbox
                    WHERE state='FAILED' AND created_at>CURRENT_TIMESTAMP-INTERVAL '1 hour') AS failed_email,
                  (SELECT count(*) FROM email_outbox
                    WHERE state='SENDING' AND available_at<CURRENT_TIMESTAMP-INTERVAL '5 minutes') AS stalled_email,
                  (SELECT count(*) FROM account_security_events
                    WHERE event_type='REFRESH_REUSE' AND created_at>CURRENT_TIMESTAMP-INTERVAL '1 hour') AS refresh_reuse
                """);
        if(signals.values().stream().anyMatch(count->((Number)count).longValue()>0))
            LOG.warn("operational_signal=unresolved_queue_summary counters={}",signals);
    }

    @Scheduled(fixedDelay=3600000)
    void pruneReplayReceipts() {
        jdbc.update("DELETE FROM privileged_step_up_receipts WHERE expires_at<CURRENT_TIMESTAMP-INTERVAL '1 hour'");
    }
}
