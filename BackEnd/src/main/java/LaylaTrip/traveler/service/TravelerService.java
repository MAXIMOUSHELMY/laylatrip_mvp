package LaylaTrip.traveler.service;

import LaylaTrip.traveler.dto.TravelerRequest;
import LaylaTrip.traveler.dto.TravelerResponse;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

@Service
public class TravelerService {

    private final JdbcTemplate jdbcTemplate;
    private final PassportVault passportVault;

    public TravelerService(JdbcTemplate jdbcTemplate, PassportVault passportVault) {
        this.jdbcTemplate = jdbcTemplate;
        this.passportVault = passportVault;
    }

    private final RowMapper<TravelerResponse> mapper =
            (rs, rowNum) -> new TravelerResponse(

                    rs.getLong("id"),

                    rs.getString("first_name"),

                    rs.getString("last_name"),

                    rs.getObject("date_of_birth",
                            LocalDate.class),

                    rs.getString("nationality"),

                    rs.getBoolean("passport_saved"),

                    rs.getObject("passport_expiry_date",
                            LocalDate.class)
            );

    @Transactional
    public TravelerResponse create(
            Long userId,
            TravelerRequest request) {

        long id = jdbcTemplate.queryForObject("""
                INSERT INTO travelers (user_id,first_name,last_name,date_of_birth,nationality,passport_expiry_date)
                VALUES (?,?,?,?,?,?) RETURNING id
                """, Long.class, userId, request.firstName().trim(), request.lastName().trim(),
                request.dateOfBirth(), request.nationality(), request.passportExpiryDate());
        var envelope = passportVault.seal(userId, id, request.passportNumber());
        if (envelope.ciphertext() != null) {
            jdbcTemplate.update("UPDATE travelers SET passport_ciphertext=?,passport_key_id=? WHERE id=?",
                    envelope.ciphertext(), envelope.keyId(), id);
        }
        return findById(id, userId);
    }

    public List<TravelerResponse> findAll(Long userId) {

        return jdbcTemplate.query(
                """
                SELECT id,first_name,last_name,date_of_birth,nationality,passport_expiry_date,
                    (passport_ciphertext IS NOT NULL OR passport_number IS NOT NULL) AS passport_saved
                FROM travelers
                WHERE user_id = ?
                ORDER BY id
                """,
                mapper,
                userId
        );
    }

    public TravelerResponse findById(
            Long id,
            Long userId) {

        var travelers = jdbcTemplate.query(
                """
                SELECT id,first_name,last_name,date_of_birth,nationality,passport_expiry_date,
                    (passport_ciphertext IS NOT NULL OR passport_number IS NOT NULL) AS passport_saved
                FROM travelers
                WHERE id = ?
                AND user_id = ?
                """,

                mapper,
                id,
                userId
        );

        if (travelers.isEmpty()) {
            throw notFound();
        }

        return travelers.getFirst();
    }

    @Transactional
    public TravelerResponse update(
            Long id,
            Long userId,
            TravelerRequest request) {

        findById(id, userId);
        var envelope = passportVault.seal(userId, id, request.passportNumber());
        var travelers = jdbcTemplate.query(
                """
                UPDATE travelers
                SET first_name = ?,
                    last_name = ?,
                    date_of_birth = ?,
                    nationality = ?,
                    passport_number = NULL,
                    passport_ciphertext = ?,
                    passport_key_id = ?,
                    passport_expiry_date = ?
                WHERE id = ?
                AND user_id = ?
                RETURNING id,first_name,last_name,date_of_birth,nationality,passport_expiry_date,
                    (passport_ciphertext IS NOT NULL) AS passport_saved
                """,

                mapper,

                request.firstName().trim(),
                request.lastName().trim(),
                request.dateOfBirth(),
                request.nationality(),
                envelope.ciphertext(),
                envelope.keyId(),
                request.passportExpiryDate(),

                id,
                userId
        );

        if (travelers.isEmpty()) {
            throw notFound();
        }

        return travelers.getFirst();
    }

    @Transactional
    public void delete(Long id, Long userId) {

        findById(id, userId);

        int deleted = jdbcTemplate.update(
                """
                DELETE FROM travelers t
                WHERE t.id = ?
                AND t.user_id = ?
                AND NOT EXISTS (
                    SELECT 1
                    FROM booking_travelers bt
                    WHERE bt.traveler_id = t.id
                )
                """,
                id,
                userId
        );

        if (deleted == 0) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Traveler cannot be deleted");
        }
    }

    private ResponseStatusException notFound() {

        return new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Traveler not found");
    }
}