package LaylaTrip.admin;

import LaylaTrip.booking.checkout.AdminBookingBridge;
import LaylaTrip.finance.BookingFinance;
import LaylaTrip.payment.workflow.PaymentWorkflow;
import LaylaTrip.provider.ProviderMoney;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

import static LaylaTrip.admin.AdminAccess.Permission.*;

@Service
class AdminOperations {
    private final JdbcTemplate jdbc;
    private final AdminAccess access;
    private final AdminAudit audit;
    private final TransactionTemplate tx;
    private final AdminBookingBridge bookings;
    private final PaymentWorkflow payment;
    private final BookingFinance finance;

    AdminOperations(JdbcTemplate jdbc, AdminAccess access, AdminAudit audit, TransactionTemplate tx,
                    AdminBookingBridge bookings, PaymentWorkflow payment, BookingFinance finance) {
        this.jdbc = jdbc;
        this.access = access;
        this.audit = audit;
        this.tx = tx;
        this.bookings = bookings;
        this.payment = payment;
        this.finance = finance;
    }

    record Rule(String kind, String currency, BigDecimal fixed, BigDecimal percentage,
                BigDecimal fee, BigDecimal discount) {}
    private record Action(long id, long booking, long owner, String kind, long requester, BigDecimal amount,
                          String currency, String quote, boolean charges, String state) {}

    List<BookingFinance.Report> financeReport(LocalDate from, LocalDate to, String currency) {
        access.require(FINANCE_READ);
        if ((from == null) != (to == null) || (from != null && (!to.isAfter(from) || to.isAfter(from.plusYears(2)))))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        return finance.report(from,to,currency);
    }

    List<Map<String,Object>> commissions(LocalDate start, LocalDate end, String currency, int limit, int offset) {
        access.require(FINANCE_READ);
        if (!end.isAfter(start) || end.isAfter(start.plusYears(2))) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        return jdbc.queryForList("""
                SELECT f.currency,b.booking_type,count(*) AS quote_count,sum(f.supplier_quote) AS supplier_quote,
                    sum(f.selling_price) AS quoted_sales,sum(f.markup) AS quoted_markup,
                    sum(f.service_fee) AS quoted_service_fee,sum(f.discount) AS quoted_discount,
                    count(f.provider_commission) AS known_provider_commissions,
                    sum(f.provider_commission) AS known_provider_commission_amount
                FROM booking_financial_snapshots f JOIN bookings b ON b.id=f.booking_id
                WHERE f.created_at>=? AND f.created_at<? AND (?='' OR f.currency=?)
                GROUP BY f.currency,b.booking_type ORDER BY f.currency,b.booking_type LIMIT ? OFFSET ?
                """, start.atStartOfDay(), end.atStartOfDay(),currency,currency,limit,offset);
    }

    List<Map<String,Object>> rules(String kind, String currency, int limit, int offset) {
        access.require(FINANCE_READ);
        return jdbc.queryForList("""
                SELECT id,kind,currency,fixed_markup,percentage,fee,discount,state,requested_by,approved_by,created_at
                FROM finance_rule_versions WHERE (?='' OR kind=?) AND (?='' OR currency=?)
                ORDER BY id DESC LIMIT ? OFFSET ?
                """,kind,kind,currency,currency,limit,offset);
    }

    @Transactional
    long propose(Rule rule) {
        long actor = access.require(FINANCE_PROPOSE);
        if (!Set.of("FLIGHT","HOTEL").contains(rule.kind())
                || !ProviderMoney.fitsOfferStorage(rule.fixed(),rule.currency())
                || !ProviderMoney.fitsOfferStorage(rule.fee(),rule.currency())
                || !ProviderMoney.fitsOfferStorage(rule.discount(),rule.currency())
                || rule.percentage().signum()<0 || rule.percentage().compareTo(new BigDecimal("1000"))>0
                || rule.percentage().stripTrailingZeros().scale()>6)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        long id = jdbc.queryForObject("""
                INSERT INTO finance_rule_versions(kind,currency,requested_by,fixed_markup,percentage,fee,discount)
                VALUES (?,?,?,?,?,?,?) RETURNING id
                """,Long.class,rule.kind(),rule.currency(),actor,rule.fixed(),rule.percentage(),rule.fee(),rule.discount());
        audit.record(actor,"FINANCE_RULE_PROPOSED","RULE",id);
        return id;
    }

    @Transactional
    void approveRule(long id) {
        long actor = access.require(FINANCE_APPROVE);
        jdbc.queryForList("SELECT pg_advisory_xact_lock(65372342)");
        access.require(FINANCE_APPROVE);
        var proposed = jdbc.queryForList("SELECT kind,currency,requested_by,state FROM finance_rule_versions WHERE id=? FOR UPDATE", id)
                .stream().findFirst().orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (actor == ((Number)proposed.get("requested_by")).longValue() || !"PROPOSED".equals(proposed.get("state"))) throw conflict();
        jdbc.update("UPDATE finance_rule_versions SET state='SUPERSEDED' WHERE kind=? AND currency=? AND state='ACTIVE'",
                proposed.get("kind"),proposed.get("currency"));
        jdbc.update("UPDATE finance_rule_versions SET state='ACTIVE',approved_by=? WHERE id=?", actor,id);
        audit.record(actor,"FINANCE_RULE_APPROVED","RULE",id);
    }

    @Transactional
    long request(long booking, String kind, BigDecimal amount, String currency, String quote, Boolean charges) {
        long actor = access.require("REFUND".equals(kind) ? FINANCE_PROPOSE : BOOKING_WRITE);
        if ("REFUND".equals(kind)) {
            if (!ProviderMoney.fitsOfferStorage(amount,currency) || amount.signum()<=0)
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        } else if (!"CANCEL".equals(kind) || quote == null || quote.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        if (!Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM bookings WHERE id=?)",
                Boolean.class,booking))) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        long id = jdbc.queryForObject("""
                INSERT INTO admin_booking_requests(booking_id,kind,requested_by,amount,currency,cancellation_quote,hotel_charges_accepted)
                VALUES (?,?,?,?,?,?,?) RETURNING id
                """, Long.class, booking,kind,actor,amount,currency,quote,charges);
        audit.record(actor,"BOOKING_" + kind + "_REQUESTED","BOOKING",booking);
        return id;
    }

    List<Map<String,Object>> requests(long booking, String kind, int limit, int offset) {
        access.require("REFUND".equals(kind) ? FINANCE_READ : BOOKING_READ);
        return jdbc.queryForList("""
                SELECT id,kind,requested_by,approved_by,amount,currency,state,created_at
                FROM admin_booking_requests WHERE booking_id=? AND kind=? ORDER BY id DESC LIMIT ? OFFSET ?
                """,booking,kind,limit,offset);
    }

    Map<String,String> approve(long id) {
        Action action = tx.execute(transaction -> {
            Action current = action(id);
            long actor = access.require("REFUND".equals(current.kind()) ? FINANCE_APPROVE : BOOKING_WRITE);
            if (current.requester()==actor || !"REQUESTED".equals(current.state())) throw conflict();
            jdbc.update("UPDATE admin_booking_requests SET state='EXECUTING',approved_by=? WHERE id=?",actor,id);
            audit.record(actor,"BOOKING_" + current.kind() + "_APPROVED","BOOKING",current.booking());
            return current;
        });
        String state;
        try {
            if ("REFUND".equals(action.kind())) {
                access.require(FINANCE_APPROVE);
                payment.change(action.owner(),action.booking(),"REFUND","admin-refund-" + id, action.amount(),action.currency(),false);
                state = "COMPLETED";
            } else {
                var result = bookings.cancel(action.owner(),action.booking(),action.quote(),action.charges());
                state = "CANCELED".equals(result.status()) ? "COMPLETED" : "UNKNOWN";
            }
        } catch (ResponseStatusException ex) {
            state = ex.getStatusCode().is4xxClientError() ? "REJECTED" : "UNKNOWN";
        } catch (RuntimeException ex) {
            state = "UNKNOWN";
        }
        finishRequest(action,state);
        return Map.of("state",state);
    }

    private void finishRequest(Action action, String state) {
        tx.executeWithoutResult(transaction -> {
            jdbc.update("UPDATE admin_booking_requests SET state=? WHERE id=? AND state='EXECUTING'",state,action.id());
            var actor = jdbc.queryForObject("SELECT approved_by FROM admin_booking_requests WHERE id=?",Long.class,action.id());
            audit.record(actor,"BOOKING_" + action.kind() + "_" + state,"BOOKING",action.booking());
        });
    }

    private Action action(long id) {
        return jdbc.query("""
                SELECT a.id,a.booking_id,b.user_id,a.kind,a.requested_by,a.amount,a.currency,a.cancellation_quote,
                    a.hotel_charges_accepted,a.state FROM admin_booking_requests a JOIN bookings b ON b.id=a.booking_id
                WHERE a.id=? FOR UPDATE OF a
                """, (rs,row) -> new Action(rs.getLong(1),rs.getLong(2),rs.getLong(3),rs.getString(4),rs.getLong(5),
                rs.getBigDecimal(6),rs.getString(7),rs.getString(8),rs.getBoolean(9),rs.getString(10)),
                id).stream().findFirst().orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    Map<String,String> reconcile(long booking) {
        long actor = access.require(RECONCILE);
        long owner = jdbc.query("SELECT user_id FROM bookings WHERE id=?", (rs,row)->rs.getLong(1),
                booking).stream().findFirst().orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        var result = bookings.reconcile(owner,booking);
        tx.executeWithoutResult(transaction -> {
            if ("CANCELED".equals(result.status())) jdbc.update("""
                    UPDATE admin_booking_requests SET state='COMPLETED'
                    WHERE booking_id=? AND kind='CANCEL' AND state IN ('EXECUTING','UNKNOWN')
                    """,booking);
            audit.record(actor,"BOOKING_RECONCILED","BOOKING",booking);
        });
        return Map.of("status",result.status());
    }

    private static ResponseStatusException conflict() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "Separate approval and valid state are required");
    }
}
