package LaylaTrip.hotel.service;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Repository
class HotelPrebookAttempts {
    private final JdbcTemplate jdbc;

    HotelPrebookAttempts(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    record Key(long userId, long providerId, String reference) {}

    boolean reserve(Key key) {
        return jdbc.update("""
                INSERT INTO hotel_prebook_attempts (user_id, provider_id, reference_hash, status)
                VALUES (?, ?, sha256(convert_to(?, 'UTF8')), 'PENDING') ON CONFLICT DO NOTHING
                """, key.userId(), key.providerId(), key.reference()) == 1;
    }

    Optional<Map<String, Object>> replay(Key key, LocalDateTime now) {
        return jdbc.query("""
                SELECT a.status AS attempt_status, s.*
                FROM hotel_prebook_attempts a
                LEFT JOIN hotel_prebook_sessions s ON s.id = a.session_id
                WHERE a.user_id = ? AND a.provider_id = ?
                AND a.reference_hash = sha256(convert_to(?, 'UTF8'))
                """, (rs, row) -> {
            switch (rs.getString("attempt_status")) {
                case "PENDING" -> throw new ResponseStatusException(HttpStatus.CONFLICT, "Prebook in progress");
                case "UNKNOWN" -> throw new ResponseStatusException(HttpStatus.CONFLICT, "Prebook outcome unavailable");
                case "UNAVAILABLE" -> throw new ResponseStatusException(HttpStatus.GONE, "Hotel offer unavailable");
                case "COMPLETED" -> {
                    var expiresAt = rs.getObject("expires_at", LocalDateTime.class);
                    if (!expiresAt.isAfter(now)) {
                        throw new ResponseStatusException(HttpStatus.GONE, "Prebook session expired");
                    }
                    return response(rs.getObject("id", UUID.class), rs.getString("status"),
                            rs.getBigDecimal("old_price"), rs.getBigDecimal("current_price"),
                            rs.getString("currency"), expiresAt);
                }
                default -> throw new IllegalStateException("Invalid prebook attempt state");
            }
        }, key.userId(), key.providerId(), key.reference()).stream().findFirst();
    }

    String reconcile(long userId, String reference) {
        var states = jdbc.query("""
                UPDATE hotel_prebook_attempts a SET status='UNKNOWN'
                FROM travel_providers p WHERE p.id=a.provider_id AND p.api_identifier='LITEAPI'
                  AND a.user_id=? AND a.reference_hash=sha256(convert_to(?, 'UTF8'))
                  AND a.status='PENDING' AND a.created_at < CURRENT_TIMESTAMP - INTERVAL '5 minutes'
                RETURNING a.status
                """, (rs, row) -> rs.getString(1), userId, reference);
        if (states.isEmpty()) {
            states = jdbc.query("""
                    SELECT a.status FROM hotel_prebook_attempts a JOIN travel_providers p ON p.id=a.provider_id
                    WHERE p.api_identifier='LITEAPI' AND a.user_id=? AND a.reference_hash=sha256(convert_to(?, 'UTF8'))
                    """, (rs, row) -> rs.getString(1), userId, reference);
        }
        return states.stream().findFirst().orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Prebook attempt not found"));
    }

    void finish(Key key, String status, UUID sessionId) {
        int changed = jdbc.update("""
                UPDATE hotel_prebook_attempts SET status = ?, session_id = ?
                WHERE user_id = ? AND provider_id = ?
                AND reference_hash = sha256(convert_to(?, 'UTF8')) AND status IN ('PENDING', 'UNKNOWN')
                """, status, sessionId, key.userId(), key.providerId(), key.reference());
        if (changed != 1) {
            throw new IllegalStateException("Prebook attempt state changed");
        }
    }

    static Map<String, Object> response(UUID sessionId, String status, BigDecimal oldPrice,
            BigDecimal currentPrice, String currency, LocalDateTime expiresAt) {
        return Map.of("sessionId", sessionId, "prebookCreated", true, "status", status,
                "oldPrice", oldPrice, "currentPrice", currentPrice, "currency", currency,
                "priceChanged", oldPrice.compareTo(currentPrice) != 0,
                "expiresAt", expiresAt.toInstant(ZoneOffset.UTC),
                "expirationType", "LOCAL_REPLAY_DEADLINE");
    }
}
