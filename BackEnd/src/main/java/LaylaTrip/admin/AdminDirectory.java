package LaylaTrip.admin;

import LaylaTrip.account.AccountSessions;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.*;

import static LaylaTrip.admin.AdminAccess.Permission.*;

@Service
class AdminDirectory {
    private final JdbcTemplate jdbc;
    private final AdminAccess access;
    private final AdminAudit audit;
    private final AccountSessions sessions;

    AdminDirectory(JdbcTemplate jdbc, AdminAccess access, AdminAudit audit, AccountSessions sessions) {
        this.jdbc = jdbc;
        this.access = access;
        this.audit = audit;
        this.sessions = sessions;
    }

    enum Metric {
        USERS("SELECT account_state AS label,count(*) AS total,count(*) FILTER(WHERE email_verified_at IS NOT NULL) AS verified "
                + "FROM users WHERE created_at>=? AND created_at<? GROUP BY account_state"),
        BOOKINGS("SELECT booking_type AS label,status,count(*) AS total FROM bookings "
                + "WHERE created_at>=? AND created_at<? GROUP BY booking_type,status"),
        TRENDS("SELECT to_char(created_at,'YYYY-MM-DD') AS label,booking_type,count(*) AS total FROM bookings "
                + "WHERE created_at>=? AND created_at<? GROUP BY label,booking_type"),
        PAYMENTS("SELECT currency AS label,gateway,status,count(*) AS total FROM payments "
                + "WHERE created_at>=? AND created_at<? GROUP BY currency,gateway,status"),
        REFUNDS("SELECT currency AS label,status,count(*) AS total FROM refunds WHERE created_at>=? AND created_at<? GROUP BY currency,status"),
        SUPPLIERS("SELECT p.api_identifier AS label,a.attempt_type,a.status,count(*) AS total FROM provider_booking_attempts a "
                + "JOIN travel_providers p ON p.id=a.provider_id WHERE a.requested_at>=? AND a.requested_at<? "
                + "GROUP BY p.api_identifier,a.attempt_type,a.status"),
        RECONCILIATION("WITH bounds AS (SELECT CAST(? AS timestamp) AS start_at, CAST(? AS timestamp) AS end_at) "
                + "SELECT 'BOOKING' AS context,status AS label,count(*) AS total FROM provider_booking_attempts,bounds "
                + "WHERE requested_at>=start_at AND requested_at<end_at AND status IN ('PENDING','UNKNOWN') GROUP BY status "
                + "UNION ALL SELECT 'HOTEL_PREBOOK',status,count(*) FROM hotel_prebook_attempts,bounds "
                + "WHERE created_at>=start_at AND created_at<end_at AND status IN ('PENDING','UNKNOWN') GROUP BY status"),
        EMAIL("SELECT state AS label,count(*) AS total FROM email_outbox WHERE created_at>=? AND created_at<? GROUP BY state"),
        SECURITY("SELECT event_type AS label,count(*) AS total FROM account_security_events WHERE created_at>=? AND created_at<? GROUP BY event_type"),
        EMPLOYEE_ACTIVITY("SELECT action AS label,count(*) AS total FROM admin_audit WHERE created_at>=? AND created_at<? GROUP BY action");
        final String sql;
        Metric(String sql) { this.sql = sql; }
    }

    List<Map<String,Object>> metric(Metric metric, LocalDate start, LocalDate end, String filter, boolean descending, int limit, int offset) {
        access.require(DASHBOARD);
        if (metric == Metric.PAYMENTS || metric == Metric.REFUNDS) access.require(FINANCE_READ);
        if (metric == Metric.SECURITY || metric == Metric.EMPLOYEE_ACTIVITY) access.require(AUDIT);
        if (start == null || end == null || !end.isAfter(start) || end.isAfter(start.plusYears(2))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Date range must be within two years");
        }
        return jdbc.queryForList("SELECT * FROM (" + metric.sql + ") m WHERE (?='' OR label=?) ORDER BY label "
                + (descending ? "DESC" : "ASC") + ", to_jsonb(m)::text LIMIT ? OFFSET ?",
                start.atStartOfDay(), end.atStartOfDay(), filter, filter, limit, offset);
    }

    List<Map<String,Object>> audit(LocalDate start, LocalDate end, String action, int limit, int offset) {
        access.require(AUDIT);
        if (!end.isAfter(start) || end.isAfter(start.plusYears(2))) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        return jdbc.queryForList("""
                SELECT id,actor,action,subject_type,subject_id,created_at FROM admin_audit
                WHERE created_at>=? AND created_at<? AND (?='' OR action=?)
                ORDER BY id DESC LIMIT ? OFFSET ?
                """, start.atStartOfDay(), end.atStartOfDay(), action, action, limit, offset);
    }

    List<Map<String,Object>> customers(String query, String state, boolean descending, int limit, int offset) {
        access.require(CUSTOMER_READ);
        return jdbc.queryForList("""
                SELECT u.id,u.full_name,u.account_state,(u.email_verified_at IS NOT NULL) AS verified,u.created_at
                FROM users u WHERE NOT EXISTS(SELECT 1 FROM staff_members s WHERE s.user_id=u.id)
                AND (strpos(lower(u.full_name),lower(?))>0 OR ?='')
                AND (?='' OR u.account_state=?)
                ORDER BY u.id
                """ + (descending ? " DESC " : " ASC ") + " LIMIT ? OFFSET ?",
                query, query, state, state, limit, offset);
    }

    Map<String,Object> customer(long id) {
        access.require(CUSTOMER_READ);
        return single(jdbc.queryForList("""
                SELECT u.id,u.full_name,u.account_state,u.locale,(u.email_verified_at IS NOT NULL) AS verified,u.created_at
                FROM users u WHERE id=? AND NOT EXISTS(SELECT 1 FROM staff_members s WHERE s.user_id=u.id)
                """, id));
    }

    List<Map<String,Object>> customerFinance(long id, boolean refunds, int limit, int offset) {
        access.require(FINANCE_READ);
        customer(id);
        String sql = refunds ? """
                SELECT r.id,r.payment_id,r.currency,r.amount,r.status,r.created_at
                FROM refunds r JOIN payments p ON p.id=r.payment_id JOIN bookings b ON b.id=p.booking_id
                WHERE b.user_id=? ORDER BY r.id DESC LIMIT ? OFFSET ?
                """ : """
                SELECT p.id,p.booking_id,p.gateway,p.currency,p.amount,p.status,p.created_at
                FROM payments p JOIN bookings b ON b.id=p.booking_id WHERE b.user_id=? ORDER BY p.id DESC LIMIT ? OFFSET ?
                """;
        return jdbc.queryForList(sql, id, limit, offset);
    }

    @Transactional
    void suspend(long id, boolean suspended) {
        long actor = access.require(CUSTOMER_WRITE);
        jdbc.queryForList("SELECT pg_advisory_xact_lock(65372341)");
        access.require(CUSTOMER_WRITE);
        if (jdbc.update("""
                UPDATE users u SET account_state=CASE WHEN ? THEN 'SUSPENDED'
                    WHEN email_verified_at IS NULL THEN 'PENDING' ELSE 'ACTIVE' END
                WHERE id=? AND NOT EXISTS(SELECT 1 FROM staff_members s WHERE s.user_id=u.id)
                    AND ((? AND account_state IN ('ACTIVE','LEGACY','PENDING')) OR (NOT ? AND account_state='SUSPENDED'))
                """, suspended, id, suspended, suspended) != 1) throw new ResponseStatusException(HttpStatus.CONFLICT);
        sessions.revokeAll(id);
        jdbc.update("UPDATE otp_challenges SET consumed=true WHERE user_id=? AND NOT consumed", id);
        audit.record(actor, suspended ? "CUSTOMER_SUSPENDED" : "CUSTOMER_REACTIVATED", "USER", id);
    }

    List<Map<String,Object>> bookings(Long user, String type, String status, LocalDate start, LocalDate end,
                                      boolean descending, int limit, int offset) {
        access.require(BOOKING_READ);
        if (!end.isAfter(start) || end.isAfter(start.plusYears(2))) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        return jdbc.queryForList("""
                SELECT id,user_id,booking_type,status,total_amount,currency,created_at FROM bookings
                WHERE (CAST(? AS bigint) IS NULL OR user_id=?) AND (?='' OR booking_type=?) AND (?='' OR status=?)
                    AND created_at>=? AND created_at<?
                ORDER BY id
                """ + (descending ? " DESC " : " ASC ") + " LIMIT ? OFFSET ?",
                user, user, type,type,status,status,start.atStartOfDay(),end.atStartOfDay(),limit,offset);
    }

    Map<String,Object> booking(long id) {
        access.require(BOOKING_READ);
        return single(jdbc.queryForList("""
                SELECT id,user_id,booking_type,status,total_amount,currency,created_at,itinerary_snapshot::text AS itinerary
                FROM bookings WHERE id=?
                """, id));
    }

    List<Map<String,Object>> bookingHistory(long id, int limit, int offset) {
        booking(id);
        return jdbc.queryForList("SELECT id,status,created_at FROM booking_events WHERE booking_id=? ORDER BY id DESC LIMIT ? OFFSET ?",
                id,limit,offset);
    }

    List<Map<String,Object>> attemptHistory(long id, int limit, int offset) {
        access.require(RECONCILE);
        booking(id);
        return jdbc.queryForList("""
                SELECT a.id,p.api_identifier,a.attempt_type,a.status,a.requested_at,a.completed_at
                FROM provider_booking_attempts a JOIN travel_providers p ON p.id=a.provider_id
                WHERE a.booking_id=? ORDER BY a.id DESC LIMIT ? OFFSET ?
                """, id,limit,offset);
    }

    @Transactional
    void assign(long id, long assignee) {
        long actor = access.require(BOOKING_WRITE);
        booking(id);
        if (!access.permissions(assignee).contains(BOOKING_READ)) throw new ResponseStatusException(HttpStatus.CONFLICT);
        jdbc.update("""
                INSERT INTO support_cases(booking_id,assignee) VALUES (?,?)
                ON CONFLICT(booking_id) DO UPDATE SET assignee=EXCLUDED.assignee
                """, id,assignee);
        audit.record(actor,"BOOKING_CASE_ASSIGNED","BOOKING",id);
    }

    @Transactional
    void note(boolean booking, long id, String body) {
        long actor = access.require(booking ? BOOKING_WRITE : CUSTOMER_WRITE);
        if (booking) booking(id); else customer(id);
        jdbc.update("INSERT INTO admin_notes(author,customer_id,booking_id,body) VALUES (?,?,?,?)",
                actor,booking ? null : id,booking ? id : null,body.trim());
        audit.record(actor,"NOTE_CREATED",booking ? "BOOKING" : "USER",id);
    }

    List<Map<String,Object>> notes(boolean booking,long id,int limit,int offset) {
        if (booking) booking(id); else customer(id);
        return jdbc.queryForList("SELECT id,author,body,created_at FROM admin_notes WHERE "
                + (booking ? "booking_id" : "customer_id") + "=? ORDER BY id DESC LIMIT ? OFFSET ?",id,limit,offset);
    }

    private static Map<String,Object> single(List<Map<String,Object>> rows) {
        return rows.stream().findFirst().orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
}
