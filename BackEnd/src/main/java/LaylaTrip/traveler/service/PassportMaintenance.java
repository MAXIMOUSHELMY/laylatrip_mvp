package LaylaTrip.traveler.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PassportMaintenance {
    private final JdbcTemplate jdbc;
    private final PassportVault vault;
    private final LaylaTrip.admin.AdminAccess admin;

    public PassportMaintenance(JdbcTemplate jdbc, PassportVault vault, LaylaTrip.admin.AdminAccess admin) {
        this.jdbc = jdbc;
        this.vault = vault;
        this.admin = admin;
    }

    private record Row(long id, long user, String legacy, String keyId, byte[] ciphertext) {}

    @Transactional
    public int migrate(int limit) {
        admin.require(LaylaTrip.admin.AdminAccess.Permission.PASSPORT_MAINTENANCE);
        if (limit < 1 || limit > 100) throw new IllegalArgumentException("Invalid passport batch size");
        String active = vault.activeKey();
        var rows = jdbc.query("""
                SELECT id,user_id,passport_number,passport_key_id,passport_ciphertext
                FROM travelers WHERE passport_number IS NOT NULL OR passport_key_id <> ?
                ORDER BY id LIMIT ? FOR UPDATE SKIP LOCKED
                """, (rs, row) -> new Row(rs.getLong(1), rs.getLong(2), rs.getString(3),
                rs.getString(4), rs.getBytes(5)), active, limit);
        for (var row : rows) {
            var envelope = row.legacy() != null ? vault.seal(row.user(), row.id(), row.legacy())
                    : vault.rotate(row.user(), row.id(), row.keyId(), row.ciphertext());
            jdbc.update("""
                    UPDATE travelers SET passport_number=NULL,passport_key_id=?,passport_ciphertext=? WHERE id=?
                    """, envelope.keyId(), envelope.ciphertext(), row.id());
        }
        return rows.size();
    }
}
