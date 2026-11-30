package LaylaTrip.admin;

import LaylaTrip.account.AccountSessions;
import LaylaTrip.account.AccountTokens;
import LaylaTrip.notification.EmailOutbox;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.time.*;
import java.util.*;

import static LaylaTrip.admin.AdminAccess.Permission.*;
import static LaylaTrip.notification.EmailOutbox.timestamp;

@Service
class StaffService implements ApplicationRunner {
    private final JdbcTemplate jdbc;
    private final AdminAccess access;
    private final AdminAudit audit;
    private final AccountSessions sessions;
    private final EmailOutbox outbox;
    private final Clock clock;
    private final String bootstrapEmail;
    private final String invitationUrl;

    StaffService(JdbcTemplate jdbc, AdminAccess access, AdminAudit audit, AccountSessions sessions,
                 EmailOutbox outbox, Clock clock, @Value("${app.admin.bootstrap-email:}") String bootstrapEmail,
                 @Value("${app.admin.invitation-url:}") String invitationUrl) {
        this.jdbc = jdbc;
        this.access = access;
        this.audit = audit;
        this.sessions = sessions;
        this.outbox = outbox;
        this.clock = clock;
        this.bootstrapEmail = bootstrapEmail;
        if (!invitationUrl.isBlank()) {
            var uri = URI.create(invitationUrl);
            if (!"https".equals(uri.getScheme()) || uri.getHost() == null || uri.getFragment() != null
                    || uri.getUserInfo() != null) throw new IllegalArgumentException("Invalid staff invitation URL");
        }
        this.invitationUrl = invitationUrl;
    }

    @Override @Transactional
    public void run(ApplicationArguments args) {
        if (bootstrapEmail.isBlank()) return;
        serialize();
        if (superCount() > 0) return;
        long user = jdbc.query("""
                SELECT id FROM users WHERE email=? AND account_state='ACTIVE' AND email_verified_at IS NOT NULL
                """, (rs, row) -> rs.getLong(1), bootstrapEmail.trim().toLowerCase(Locale.ROOT)).stream()
                .findFirst().orElseThrow(() -> new IllegalStateException("Bootstrap account must already be verified"));
        jdbc.update("""
                INSERT INTO staff_members(user_id,role,active) VALUES (?,'SUPER_ADMIN',true)
                ON CONFLICT(user_id) DO UPDATE SET role='SUPER_ADMIN',active=true
                """, user);
        sessions.revokeAll(user);
        audit.record(user, "STAFF_BOOTSTRAP", "USER", user);
    }

    List<Map<String,Object>> list(String search, String role, Boolean active, int limit, int offset) {
        access.require(STAFF_READ);
        return jdbc.queryForList("""
                SELECT s.user_id,u.full_name,s.role,s.active,s.department_id
                FROM staff_members s JOIN users u ON u.id=s.user_id
                WHERE (strpos(lower(u.full_name),lower(?))>0 OR ?='') AND (?='' OR s.role=?)
                    AND (CAST(? AS boolean) IS NULL OR s.active=?)
                ORDER BY s.user_id DESC LIMIT ? OFFSET ?
                """,
                search, search, role, role, active, active, limit, offset);
    }

    @Transactional
    void invite(long user, AdminAccess.Role role, Long department) {
        long actor = access.require(STAFF_MANAGE);
        serialize();
        access.require(STAFF_MANAGE);
        if (!outbox.configured() || invitationUrl.isBlank()) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
        var recipient = jdbc.query("""
                SELECT email,locale FROM users WHERE id=? AND account_state='ACTIVE' AND email_verified_at IS NOT NULL FOR UPDATE
                """, (rs, row) -> new String[]{rs.getString(1),rs.getString(2)}, user).stream()
                .findFirst().orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Verified account required"));
        int inserted = jdbc.update("""
                INSERT INTO staff_members(user_id,role,department_id) VALUES (?,?,?) ON CONFLICT DO NOTHING
                """, user, role.name(), department);
        if (inserted != 1) throw new ResponseStatusException(HttpStatus.CONFLICT, "Staff membership already exists");
        String token = AccountTokens.token();
        Instant expires = clock.instant().plusSeconds(86400);
        jdbc.update("INSERT INTO staff_invites(digest,user_id,expires_at) VALUES (?,?,?)", AccountTokens.digest(token), user, timestamp(expires));
        outbox.enqueue("staff-invite:" + user, "STAFF_INVITE", recipient[0], recipient[1],
                invitationUrl + "#" + token, expires, null);
        audit.record(actor, "STAFF_INVITED", "USER", user);
    }

    @Transactional
    public void accept(long user, String token) {
        serialize();
        if (jdbc.update("""
                UPDATE staff_invites SET used_at=? WHERE digest=? AND user_id=? AND used_at IS NULL AND expires_at>?
                """, timestamp(clock.instant()), AccountTokens.digest(token), user, timestamp(clock.instant())) != 1) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        if (jdbc.update("""
                UPDATE staff_members s SET active=true WHERE user_id=? AND EXISTS(
                    SELECT 1 FROM users u WHERE u.id=s.user_id AND u.account_state='ACTIVE' AND u.email_verified_at IS NOT NULL)
                """, user) != 1) throw new ResponseStatusException(HttpStatus.CONFLICT);
        sessions.revokeAll(user);
        audit.record(user, "STAFF_INVITE_ACCEPTED", "USER", user);
    }

    @Transactional
    void change(long user, AdminAccess.Role role, boolean active, Long department) {
        long actor = access.require(STAFF_MANAGE);
        serialize();
        access.require(STAFF_MANAGE);
        var current = jdbc.query("SELECT role,active FROM staff_members WHERE user_id=?", (rs, row) ->
                new Object[]{rs.getString(1), rs.getBoolean(2)}, user).stream().findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if ("SUPER_ADMIN".equals(current[0]) && Boolean.TRUE.equals(current[1])
                && (!active || role != AdminAccess.Role.SUPER_ADMIN) && superCount() <= 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "At least one super admin is required");
        }
        jdbc.queryForObject("SELECT id FROM users WHERE id=? FOR UPDATE",Long.class,user);
        if (active && !Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS(SELECT 1 FROM users WHERE id=? AND account_state='ACTIVE' AND email_verified_at IS NOT NULL)
                """, Boolean.class, user))) throw new ResponseStatusException(HttpStatus.CONFLICT);
        jdbc.update("UPDATE staff_members SET role=?,active=?,department_id=? WHERE user_id=?", role.name(), active, department, user);
        jdbc.update("UPDATE staff_invites SET used_at=? WHERE user_id=? AND used_at IS NULL", timestamp(clock.instant()), user);
        sessions.revokeAll(user);
        audit.record(actor, "STAFF_ROLE_OR_STATUS_CHANGED", "USER", user);
    }

    @Transactional
    long department(String name, Long id, boolean active) {
        long actor = access.require(STAFF_MANAGE);
        serialize();
        access.require(STAFF_MANAGE);
        long target = id == null ? jdbc.queryForObject("INSERT INTO staff_departments(name,active) VALUES (?,?) RETURNING id",
                Long.class, name.trim(), active) : id;
        if (id != null && jdbc.update("UPDATE staff_departments SET name=?,active=? WHERE id=?", name.trim(), active, id) != 1)
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        audit.record(actor, "STAFF_DEPARTMENT_UPDATED", "DEPARTMENT", target);
        return target;
    }

    List<Map<String,Object>> directory() {
        access.require(STAFF_READ);
        return jdbc.queryForList("SELECT id,name,active FROM staff_departments ORDER BY name LIMIT 100");
    }

    @Transactional
    long group(String name, Set<AdminAccess.Permission> permissions) {
        long actor = access.require(STAFF_MANAGE);
        serialize();
        access.require(STAFF_MANAGE);
        if (permissions.contains(STAFF_MANAGE)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        long id = jdbc.queryForObject("INSERT INTO staff_groups(name) VALUES (?) RETURNING id", Long.class, name.trim());
        for (var permission : permissions) jdbc.update("INSERT INTO staff_group_permissions VALUES (?,?)", id, permission.name());
        audit.record(actor, "STAFF_GROUP_CREATED", "GROUP", id);
        return id;
    }

    @Transactional
    void grant(long user, Set<AdminAccess.Permission> permissions, Set<Long> groups) {
        long actor = access.require(STAFF_MANAGE);
        serialize();
        access.require(STAFF_MANAGE);
        if (permissions.contains(STAFF_MANAGE)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        if (!Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM staff_members WHERE user_id=?)",
                Boolean.class, user))) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        jdbc.update("DELETE FROM staff_permissions WHERE user_id=?", user);
        jdbc.update("DELETE FROM staff_group_members WHERE user_id=?", user);
        for (var permission : permissions) jdbc.update("INSERT INTO staff_permissions VALUES (?,?)", user, permission.name());
        for (long group : groups) jdbc.update("INSERT INTO staff_group_members VALUES (?,?)", group, user);
        sessions.revokeAll(user);
        audit.record(actor, "STAFF_PERMISSIONS_CHANGED", "USER", user);
    }

    private void serialize() {
        jdbc.queryForList("SELECT pg_advisory_xact_lock(65372341)");
    }

    private long superCount() {
        return jdbc.queryForObject("""
                SELECT count(*) FROM staff_members s JOIN users u ON u.id=s.user_id WHERE s.active AND s.role='SUPER_ADMIN'
                AND u.account_state='ACTIVE' AND u.email_verified_at IS NOT NULL
                """, Long.class);
    }
}
