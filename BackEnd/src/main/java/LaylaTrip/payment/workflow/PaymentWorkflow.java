package LaylaTrip.payment.workflow;

import LaylaTrip.provider.ProviderMoney;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.security.MessageDigest;
import java.time.OffsetDateTime;
import java.util.List;

@Service
public class PaymentWorkflow {
    private final JdbcTemplate jdbc;
    private final PaymentGateway gateway;
    private final LaylaTrip.notification.BusinessNotifications notifications;
    private final boolean enabled;

    public PaymentWorkflow(JdbcTemplate jdbc, PaymentGateway gateway,
                           LaylaTrip.notification.BusinessNotifications notifications,
                           @org.springframework.beans.factory.annotation.Value("${app.payment.sandbox-enabled:false}") boolean enabled) {
        this.jdbc = jdbc;
        this.gateway = gateway;
        this.notifications = notifications;
        this.enabled = enabled;
    }

    public record PaymentView(long id, long bookingId, String status, BigDecimal amount, String currency,
                              String transactionReference, boolean simulated) {}
    public record Event(String operation, String outcome, BigDecimal amount, String reference, OffsetDateTime at) {}
    private record Booking(long id, String status, BigDecimal amount, String currency) {}
    private record Command(String operation, BigDecimal amount) {}

    @Transactional
    public PaymentView intent(long user, long bookingId, String key, BigDecimal amount, String currency) {
        requireSandbox();
        requireKey(key);
        Booking booking = booking(user, bookingId);
        verifyAmount(booking.amount(), booking.currency(), amount, currency);
        PaymentView view = byBooking(bookingId);
        if (view == null) {
            if (!"PENDING".equals(booking.status())) throw conflict();
            view = createIntent(bookingId, amount, currency);
        }
        record(view, key, "INTENT", amount, "ACCEPTED");
        return view;
    }

    @Transactional
    public void authorizeCheckout(long bookingId, BigDecimal amount, String currency) {
        var booking = lockBooking(bookingId, null);
        verifyAmount(booking.amount(), booking.currency(), amount, currency);
        if (!"SUBMITTING".equals(booking.status())) throw conflict();
        PaymentView payment = createIntent(bookingId, amount, currency);
        record(payment, "internal:intent", "INTENT", amount, "ACCEPTED");
        authorize(payment, "internal:authorize", false);
    }

    private PaymentView createIntent(long bookingId, BigDecimal amount, String currency) {
        return jdbc.queryForObject("""
                INSERT INTO payments(booking_id,gateway,gateway_payment_reference,amount,currency,status)
                VALUES (?,?,?,?,?,'SIMULATED_PENDING') RETURNING *
                """, (rs, row) -> payment(rs), bookingId, gateway.name(), "simulation-" + bookingId, amount, currency);
    }

    public PaymentView detail(long user, long bookingId) {
        PaymentView view = jdbc.query("""
                SELECT p.* FROM payments p JOIN bookings b ON b.id=p.booking_id
                WHERE b.id=? AND b.user_id=? AND p.gateway='SANDBOX_SIMULATED'
                """, (rs, row) -> payment(rs), bookingId, user).stream().findFirst().orElse(null);
        if (view == null) throw notFound();
        return view;
    }

    public List<Event> history(long user, long bookingId) {
        return jdbc.query("""
                SELECT operation,outcome,amount,transaction_reference,created_at
                FROM payment_operations WHERE payment_id=? ORDER BY id
                """, (rs, row) -> new Event(rs.getString(1), rs.getString(2), rs.getBigDecimal(3),
                rs.getString(4), rs.getObject(5, OffsetDateTime.class)), detail(user, bookingId).id());
    }

    @Transactional
    public PaymentView change(long user, long id, String operation, String key, BigDecimal amount,
                              String currency, boolean simulateFailure) {
        requireSandbox();
        requireKey(key);
        Booking booking = booking(user, id);
        PaymentView payment = required(id);
        String requested = simulateFailure && "AUTHORIZE".equals(operation) ? "AUTHORIZE_DECLINE" : operation;
        if (!payment.currency().equals(currency) || !ProviderMoney.fitsOfferStorage(amount, currency)
                || amount.signum() <= 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid payment amount or currency");
        if (!"REFUND".equals(operation)) verifyAmount(payment.amount(), payment.currency(), amount, currency);
        if (replayed(payment, key, requested, amount)) return payment;
        switch (operation) {
            case "AUTHORIZE" -> {
                if (!"PENDING".equals(booking.status())) throw conflict();
                authorize(payment, key, simulateFailure);
            }
            case "CAPTURE" -> {
                if (!"CONFIRMED".equals(booking.status())) throw conflict();
                transition(payment, "SIMULATED_AUTHORIZED", "SIMULATED_CAPTURED", key, "CAPTURE", amount);
            }
            case "VOID" -> {
                if (!"PENDING".equals(booking.status())) throw conflict();
                transition(payment, "SIMULATED_AUTHORIZED", "SIMULATED_VOIDED", key, "VOID", amount);
            }
            case "REFUND" -> {
                if (!List.of("CANCELED", "REJECTED").contains(booking.status())) throw conflict();
                refund(payment, key, amount);
            }
            default -> throw conflict();
        }
        return required(id);
    }

    @Transactional
    public void bookingOutcome(long bookingId, String outcome) {
        if (!outcome.equals(lockBooking(bookingId, null).status())) throw conflict();
        PaymentView payment = required(bookingId);
        switch (outcome) {
            case "CONFIRMED" -> transition(payment, "SIMULATED_AUTHORIZED", "SIMULATED_CAPTURED",
                        "internal:capture", "CAPTURE", payment.amount());
            case "REJECTED" -> {
                if ("SIMULATED_AUTHORIZED".equals(payment.status())) {
                    transition(payment, "SIMULATED_AUTHORIZED", "SIMULATED_VOIDED",
                            "internal:void", "VOID", payment.amount());
                } else if (List.of("SIMULATED_CAPTURED", "SIMULATED_PARTIALLY_REFUNDED").contains(payment.status())) {
                    refund(payment, "internal:compensation", payment.amount().subtract(refunded(payment.id())));
                }
            }
            case "CANCELED" -> {
                if ("SIMULATED_CAPTURED".equals(payment.status())) {
                    transition(payment, "SIMULATED_CAPTURED", "SIMULATED_CANCELED",
                            "internal:supplier-canceled", "SUPPLIER_CANCELED", null);
                }
            }
            default -> throw conflict();
        }
    }

    @Transactional
    public PaymentView reconcile(long user, long bookingId) {
        requireSandbox();
        booking(user, bookingId);
        PaymentView payment = required(bookingId);
        if (!"SIMULATED_UNKNOWN".equals(payment.status())) return payment;
        var result = gateway.reconcile(payment.transactionReference());
        if (result != PaymentGateway.Outcome.UNKNOWN) applyAuthorization(payment, "internal:reconcile", "RECONCILE", result);
        else record(payment, "internal:reconcile-unknown", "RECONCILE", null, "UNKNOWN");
        return required(bookingId);
    }

    @Transactional
    public void webhook(String eventId, byte[] digest, long bookingId, String reference,
                        BigDecimal amount, String currency, PaymentGateway.Outcome outcome) {
        requireSandbox();
        int inserted = jdbc.update("""
                INSERT INTO payment_webhook_receipts(event_id,payload_digest) VALUES (?,?)
                ON CONFLICT DO NOTHING
                """, eventId, digest);
        if (inserted == 0) {
            byte[] existing = jdbc.queryForObject("SELECT payload_digest FROM payment_webhook_receipts WHERE event_id=?",
                    byte[].class, eventId);
            if (!MessageDigest.isEqual(existing, digest)) throw conflict();
            return;
        }
        Booking booking = lockBooking(bookingId, null);
        PaymentView payment = required(bookingId);
        verifyAmount(payment.amount(), payment.currency(), amount, currency);
        if (!payment.transactionReference().equals(reference) || !"PENDING".equals(booking.status())
                || !List.of("SIMULATED_PENDING", "SIMULATED_UNKNOWN").contains(payment.status())) throw conflict();
        applyAuthorization(payment, "webhook:" + eventId, "WEBHOOK_AUTHORIZE", outcome);
    }

    private void authorize(PaymentView payment, String key, boolean failed) {
        if (!"SIMULATED_PENDING".equals(payment.status())) throw conflict();
        var result = gateway.authorize(payment.transactionReference(), payment.amount(), payment.currency(), failed);
        applyAuthorization(payment, key, failed ? "AUTHORIZE_DECLINE" : "AUTHORIZE", result);
        if ("internal:authorize".equals(key) && result != PaymentGateway.Outcome.SUCCEEDED) throw conflict();
    }

    private void applyAuthorization(PaymentView payment, String key, String operation, PaymentGateway.Outcome result) {
        String next = switch (result) {
            case SUCCEEDED -> "SIMULATED_AUTHORIZED";
            case FAILED -> "SIMULATED_FAILED";
            case UNKNOWN -> "SIMULATED_UNKNOWN";
        };
        transition(payment, payment.status(), next, key, operation, payment.amount());
    }

    private void refund(PaymentView payment, String key, BigDecimal amount) {
        if (!List.of("SIMULATED_CAPTURED", "SIMULATED_CANCELED", "SIMULATED_PARTIALLY_REFUNDED")
                .contains(payment.status())) throw conflict();
        BigDecimal already = refunded(payment.id());
        int comparison = already.add(amount).compareTo(payment.amount());
        if (comparison > 0) throw conflict();
        String reference = record(payment, key, "REFUND", amount, "SIMULATED_REFUNDED");
        jdbc.update("""
                INSERT INTO refunds(payment_id,gateway_refund_reference,amount,currency,status)
                VALUES (?,?,?,?,'SIMULATED_REFUNDED')
                """, payment.id(), reference, amount, payment.currency());
        update(payment, comparison == 0 ? "SIMULATED_REFUNDED" : "SIMULATED_PARTIALLY_REFUNDED");
        notifications.refunded(payment.bookingId(),reference);
    }

    private BigDecimal refunded(long paymentId) {
        return jdbc.queryForObject("""
                SELECT COALESCE(SUM(amount),0) FROM refunds WHERE payment_id=? AND status='SIMULATED_REFUNDED'
                """, BigDecimal.class, paymentId);
    }

    private void transition(PaymentView payment, String expected, String next, String key,
                            String operation, BigDecimal amount) {
        if (!expected.equals(payment.status())) throw conflict();
        update(payment, next);
        record(payment, key, operation, amount, next);
    }

    private void update(PaymentView payment, String next) {
        if (jdbc.update("UPDATE payments SET status=? WHERE id=? AND status=?",
                next, payment.id(), payment.status()) != 1) throw conflict();
    }

    private String record(PaymentView payment, String key, String operation, BigDecimal amount, String outcome) {
        String reference = jdbc.query("""
                INSERT INTO payment_operations(payment_id,request_key,operation,amount,outcome,transaction_reference)
                VALUES (?,?,?,?,?,?) ON CONFLICT(payment_id,request_key) DO NOTHING RETURNING transaction_reference
                """, (rs, row) -> rs.getString(1), payment.id(), key, operation, amount, outcome,
                "sim-tx-" + java.util.UUID.randomUUID()).stream().findFirst().orElse(null);
        if (reference == null && !replayed(payment, key, operation, amount)) throw conflict();
        return reference;
    }

    private boolean replayed(PaymentView payment, String key, String operation, BigDecimal amount) {
        Command prior = jdbc.query("SELECT operation,amount FROM payment_operations WHERE payment_id=? AND request_key=?",
                (rs, row) -> new Command(rs.getString(1), rs.getBigDecimal(2)), payment.id(), key)
                .stream().findFirst().orElse(null);
        if (prior == null) return false;
        if (!prior.operation().equals(operation) || (amount == null ? prior.amount() != null
                : prior.amount() == null || amount.compareTo(prior.amount()) != 0)) throw conflict();
        return true;
    }

    private Booking booking(long user, long bookingId) { return lockBooking(bookingId, user); }

    private Booking lockBooking(long id, Long user) {
        String scope = user == null ? "" : " AND user_id=?";
        Object[] args = user == null ? new Object[]{id} : new Object[]{id, user};
        return jdbc.query("SELECT * FROM bookings WHERE id=?" + scope + " FOR UPDATE",
                (rs, row) -> new Booking(rs.getLong("id"), rs.getString("status"), rs.getBigDecimal("total_amount"),
                rs.getString("currency")), args).stream().findFirst().orElseThrow(PaymentWorkflow::notFound);
    }

    private PaymentView byBooking(long id) {
        return jdbc.query("SELECT * FROM payments WHERE booking_id=? AND gateway='SANDBOX_SIMULATED' FOR UPDATE",
                (rs, row) -> payment(rs), id).stream().findFirst().orElse(null);
    }

    private PaymentView required(long id) {
        PaymentView payment = byBooking(id);
        if (payment == null) throw notFound();
        return payment;
    }

    private static PaymentView payment(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new PaymentView(rs.getLong("id"), rs.getLong("booking_id"), rs.getString("status"),
                rs.getBigDecimal("amount"), rs.getString("currency"), rs.getString("gateway_payment_reference"), true);
    }

    private static void verifyAmount(BigDecimal expected, String currency, BigDecimal requested, String requestedCurrency) {
        if (!currency.equals(requestedCurrency) || !ProviderMoney.fitsOfferStorage(requested, requestedCurrency)
                || expected.compareTo(requested) != 0 || requested.signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Amount or currency differs from the booking");
        }
    }

    private void requireSandbox() {
        if (!enabled) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Sandbox payments unavailable");
    }

    private static void requireKey(String key) {
        if (key == null || !key.matches("[A-Za-z0-9_-]{8,80}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid idempotency key");
        }
    }

    private static ResponseStatusException conflict() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "Payment operation conflicts with current state");
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment or booking not found");
    }
}
