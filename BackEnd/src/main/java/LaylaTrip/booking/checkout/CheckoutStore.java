package LaylaTrip.booking.checkout;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

@Repository
class CheckoutStore {
    private static final String DETAILS = """
            SELECT b.*, p.status AS payment_status,
                   coalesce(f.confirmation_reference, h.confirmation_number) AS confirmation_reference
            FROM bookings b
            LEFT JOIN flight_bookings f ON f.booking_id = b.id
            LEFT JOIN hotel_bookings h ON h.booking_id = b.id
            LEFT JOIN payments p ON p.booking_id = b.id AND p.gateway = 'SANDBOX_SIMULATED'
            """;
    private final JdbcTemplate jdbc;
    private final ObjectMapper json;

    CheckoutStore(JdbcTemplate jdbc, ObjectMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    JdbcTemplate jdbc() { return jdbc; }

    record Offer(long id, long provider, String reference, BigDecimal amount, String currency,
            Instant expiresAt, LocalDate travelDate, JsonNode itinerary, JsonNode occupancies) {}
    record Passenger(long id, String firstName, String lastName, LocalDate dateOfBirth, String email) {}
    record Replay(long id, byte[] fingerprint) {}
    record Attempt(long id, long provider, String reference, String state, Instant requested, String type) {}
    record Event(String status, Instant at) {}

    Offer flight(long user, String reference) {
        return jdbc.query("""
                SELECT f.*, jsonb_build_object('segments', COALESCE((
                    SELECT jsonb_agg(jsonb_build_object('origin', dep.iata_code, 'destination', arr.iata_code,
                        'airline', s.airline_name, 'flightNumber', s.flight_number, 'departureAt', s.departure_at,
                        'arrivalAt', s.arrival_at, 'slice', s.slice_order) ORDER BY s.segment_order)
                    FROM flight_segments s JOIN airports dep ON dep.id=s.departure_airport_id
                    JOIN airports arr ON arr.id=s.arrival_airport_id WHERE s.flight_offer_id=f.id
                ), '[]'::jsonb)) AS itinerary
                FROM flight_offers f JOIN flight_offer_users u ON u.flight_offer_id=f.id
                JOIN travel_providers p ON p.id=f.provider_id
                WHERE u.user_id=? AND f.provider_offer_reference=? AND p.api_identifier='DUFFEL' AND p.is_active
                """, (rs, row) -> new Offer(rs.getLong("id"), rs.getLong("provider_id"),
                reference, rs.getBigDecimal("total_price"), rs.getString("currency"), utc(rs.getObject(
                "expires_at", LocalDateTime.class)), rs.getObject("departure_at", LocalDateTime.class).toLocalDate(),
                json.readTree(rs.getString("itinerary")), null), user, reference).stream().findFirst().orElse(null);
    }

    Offer hotel(long user, UUID session) {
        return jdbc.query("""
                SELECT h.id, h.provider_id, h.check_in, h.occupancy_snapshot, s.provider_prebook_reference,
                       s.current_price, s.currency, least(s.expires_at,h.expires_at) AS deadline,
                       jsonb_build_object('hotelName', property.name, 'checkIn', h.check_in,
                           'checkOut', h.check_out, 'rooms', h.rooms_count, 'guests', h.guests_count,
                           'roomDescription', h.room_description) AS itinerary
                FROM hotel_prebook_sessions s JOIN hotel_offers h ON h.id=s.hotel_offer_id
                JOIN hotels property ON property.id=h.hotel_id
                JOIN travel_providers p ON p.id=h.provider_id
                WHERE s.id=? AND h.user_id=? AND p.api_identifier='LITEAPI' AND p.is_active
                """, (rs, row) -> new Offer(rs.getLong("id"), rs.getLong("provider_id"),
                rs.getString("provider_prebook_reference"), rs.getBigDecimal("current_price"),
                rs.getString("currency"), utc(rs.getObject("deadline", LocalDateTime.class)),
                rs.getObject("check_in", LocalDate.class), json.readTree(rs.getString("itinerary")),
                readNullable(rs.getString("occupancy_snapshot"))), session, user).stream().findFirst().orElse(null);
    }

    Passenger traveler(long user, long id) {
        return jdbc.query("""
                SELECT t.first_name,t.last_name,t.date_of_birth,u.email
                FROM travelers t JOIN users u ON u.id=t.user_id
                WHERE t.id=? AND t.user_id=? FOR KEY SHARE OF t
                """, (rs, row) -> new Passenger(id, rs.getString("first_name"), rs.getString("last_name"),
                rs.getObject("date_of_birth", LocalDate.class), rs.getString("email")),
                id, user).stream().findFirst().orElse(null);
    }

    Replay replay(long user, String key) {
        return jdbc.query("SELECT id, request_fingerprint FROM bookings WHERE user_id=? AND request_key=?",
                (rs, row) -> new Replay(rs.getLong(1), rs.getBytes(2)), user, key).stream().findFirst().orElse(null);
    }

    Long insert(long user, String kind, String key, byte[] fingerprint, String offerKey, BigDecimal amount,
            String currency, JsonNode itinerary, byte[] encrypted, String snapshotKey) {
        return jdbc.query("""
                INSERT INTO bookings(user_id,booking_type,status,total_amount,currency,request_key,
                    request_fingerprint,offer_key,itinerary_snapshot,traveler_snapshot,snapshot_key_id)
                VALUES (?,?,'SUBMITTING',?,?,?,?,?,CAST(? AS jsonb),?,?)
                ON CONFLICT DO NOTHING RETURNING id
                """, (rs, row) -> rs.getLong(1), user, kind, amount, currency, key, fingerprint, offerKey,
                itinerary.toString(), encrypted, snapshotKey).stream().findFirst().orElse(null);
    }

    void event(long id, String status) {
        jdbc.update("INSERT INTO booking_events(booking_id,status) VALUES (?,?)", id, status);
    }

    boolean transition(long id, String from, String to) {
        if (jdbc.update("UPDATE bookings SET status=? WHERE id=? AND status=?", to, id, from) == 0) return false;
        event(id, to);
        return true;
    }

    void attempt(long id, long provider, String type) {
        jdbc.update("""
                INSERT INTO provider_booking_attempts(booking_id,provider_id,attempt_type,status,idempotency_key)
                VALUES (?,?,?,'PENDING',?)
                """, id, provider, type, "sandbox-" + type + "-" + id);
    }

    void recordBookingReference(long id, String reference) {
        jdbc.update("""
                UPDATE provider_booking_attempts SET external_reference=?
                WHERE booking_id=? AND attempt_type='BOOK' AND external_reference IS NULL
                    AND status IN ('PENDING','UNKNOWN')
                """,reference,id);
    }

    void attemptOutcome(long id, String type, String state, String reference) {
        jdbc.update("""
                UPDATE provider_booking_attempts SET status=?,external_reference=coalesce(?,external_reference),
                    completed_at=CASE WHEN ? IN ('CONFIRMED','REJECTED','CANCELED') THEN LOCALTIMESTAMP ELSE NULL END
                WHERE booking_id=? AND attempt_type=?
                """, state, reference, state, id, type);
    }

    Attempt lastAttempt(long id, String type) {
        return jdbc.query("""
                SELECT id,provider_id,external_reference,status,requested_at,attempt_type
                FROM provider_booking_attempts WHERE booking_id=? AND attempt_type=? ORDER BY id DESC LIMIT 1
                """, (rs, row) -> new Attempt(rs.getLong(1), rs.getLong(2), rs.getString(3), rs.getString(4),
                utc(rs.getObject(5, LocalDateTime.class)), rs.getString(6)), id, type).stream().findFirst().orElse(null);
    }

    List<Event> history(long id) {
        return jdbc.query("SELECT status,created_at FROM booking_events WHERE booking_id=? ORDER BY id",
                (rs, row) -> new Event(rs.getString(1), rs.getObject(2, java.time.OffsetDateTime.class).toInstant()), id);
    }

    BookingResponse detail(long user, long id) {
        return details(" WHERE b.user_id=? AND b.id=?", user, id).stream().findFirst().orElse(null);
    }

    List<BookingResponse> list(long user, long before) {
        return details(" WHERE b.user_id=? AND b.id < ? ORDER BY b.id DESC LIMIT 50", user, before);
    }

    private List<BookingResponse> details(String condition, Object... args) {
        return jdbc.query(DETAILS + condition, (rs, row) -> new BookingResponse(rs.getLong("id"),
                rs.getString("booking_type"), rs.getString("status"), rs.getBigDecimal("total_amount"),
                rs.getString("currency"), rs.getString("payment_status"), rs.getString("payment_status") != null,
                rs.getString("confirmation_reference"), readNullable(rs.getString("itinerary_snapshot")),
                utc(rs.getObject("created_at", LocalDateTime.class))), args);
    }

    private JsonNode readNullable(String value) {
        return value == null ? null : json.readTree(value);
    }

    static Instant utc(LocalDateTime date) {
        return date == null ? null : date.toInstant(ZoneOffset.UTC);
    }
}
