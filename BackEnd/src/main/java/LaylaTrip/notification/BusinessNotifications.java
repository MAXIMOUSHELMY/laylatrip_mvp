package LaylaTrip.notification;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

import static LaylaTrip.notification.EmailOutbox.timestamp;

@Service
public class BusinessNotifications {
    private final JdbcTemplate jdbc;
    private final EmailOutbox outbox;
    private final Clock clock;

    public BusinessNotifications(JdbcTemplate jdbc, EmailOutbox outbox, Clock clock) {
        this.jdbc=jdbc;this.outbox=outbox;this.clock=clock;
    }

    public void confirmed(long booking, boolean flight) {
        if (!Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS(SELECT 1 FROM bookings b JOIN provider_booking_attempts a ON a.booking_id=b.id
                    JOIN payments p ON p.booking_id=b.id WHERE b.id=? AND b.status='CONFIRMED'
                    AND a.attempt_type='BOOK' AND a.status='CONFIRMED' AND a.external_reference IS NOT NULL
                    AND p.gateway='SANDBOX_SIMULATED' AND p.status='SIMULATED_CAPTURED')
                """,Boolean.class,booking))) return;
        String key = "booking:" + booking + ":";
        job(booking, flight ? "FLIGHT_CONFIRMED" : "HOTEL_CONFIRMED", key + "confirmed",clock.instant());
        job(booking,"PAYMENT_CONFIRMED",key + "payment-captured",clock.instant());
        jdbc.update("""
                INSERT INTO notification_business_jobs(booking_id,template,dedupe_key,due_at)
                SELECT id,'TRIP_REMINDER',?,GREATEST(CAST(? AS timestamptz),
                    (CASE WHEN booking_type='FLIGHT' THEN
                       (itinerary_snapshot #>> '{segments,0,departureAt}')::timestamp
                     ELSE (itinerary_snapshot->>'checkIn')::timestamp END) AT TIME ZONE 'UTC' - INTERVAL '1 day')
                FROM bookings WHERE id=? AND (CASE WHEN booking_type='FLIGHT' THEN
                    (itinerary_snapshot #>> '{segments,0,departureAt}')::timestamp
                    ELSE (itinerary_snapshot->>'checkIn')::timestamp END)>CAST(? AS timestamptz) AT TIME ZONE 'UTC'
                ON CONFLICT(dedupe_key) DO NOTHING
                """,key + "trip",timestamp(clock.instant()),booking,timestamp(clock.instant()));
    }

    public void canceled(long booking) { job(booking,"CANCELED","booking:" + booking + ":canceled",clock.instant()); }

    public void refunded(long booking,String transactionReference) {
        job(booking,"REFUND","refund:" + transactionReference,clock.instant());
    }

    private void job(long booking,String template,String key,Instant dueAt) {
        jdbc.update("""
                INSERT INTO notification_business_jobs(booking_id,template,dedupe_key,due_at)
                VALUES (?,?,?,?) ON CONFLICT(dedupe_key) DO NOTHING
                """,booking,template,key,timestamp(dueAt));
    }

    private record Job(long id,long booking,String template,String key,String email,String locale,
                       String bookingStatus,String accountState,boolean verified) {}

    @Scheduled(fixedDelayString="${app.email.business-poll-ms:5000}")
    @Transactional
    public void queueDue() {
        if (!outbox.configured()) return;
        var jobs = jdbc.query("""
                SELECT j.id,j.booking_id,j.template,j.dedupe_key,u.email,u.locale,b.status,u.account_state,
                    u.email_verified_at IS NOT NULL FROM notification_business_jobs j
                JOIN bookings b ON b.id=j.booking_id JOIN users u ON u.id=b.user_id
                WHERE NOT j.processed AND j.due_at<=? ORDER BY j.id LIMIT 25 FOR UPDATE OF j SKIP LOCKED
                """, (rs,row)->new Job(rs.getLong(1),rs.getLong(2),rs.getString(3),rs.getString(4),rs.getString(5),
                rs.getString(6),rs.getString(7),rs.getString(8),rs.getBoolean(9)),timestamp(clock.instant()));
        for (var job : jobs) {
            if (job.verified() && "ACTIVE".equals(job.accountState()) &&
                    (!"TRIP_REMINDER".equals(job.template()) || "CONFIRMED".equals(job.bookingStatus()))) {
                outbox.enqueue(job.key(),job.template(),job.email(),job.locale(),"",null,null);
                if ("TRIP_REMINDER".equals(job.template())) {
                    jdbc.update("UPDATE email_outbox SET business_booking_id=? WHERE dedupe_key=?",job.booking(),job.key());
                }
            }
            jdbc.update("UPDATE notification_business_jobs SET processed=true WHERE id=?",job.id());
        }
    }
}
