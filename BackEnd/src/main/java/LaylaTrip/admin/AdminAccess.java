package LaylaTrip.admin;

import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

@Component
public class AdminAccess {
    public enum Permission { DASHBOARD, STAFF_READ, STAFF_MANAGE, CUSTOMER_READ, CUSTOMER_WRITE,
        BOOKING_READ, BOOKING_WRITE, RECONCILE, FINANCE_READ, FINANCE_PROPOSE, FINANCE_APPROVE, AUDIT, PASSPORT_MAINTENANCE }
    public enum Role {
        SUPER_ADMIN(EnumSet.allOf(Permission.class)),
        ADMIN(EnumSet.of(Permission.DASHBOARD, Permission.STAFF_READ, Permission.CUSTOMER_READ,
                Permission.CUSTOMER_WRITE, Permission.BOOKING_READ, Permission.BOOKING_WRITE,
                Permission.RECONCILE, Permission.FINANCE_READ, Permission.AUDIT, Permission.PASSPORT_MAINTENANCE)),
        BOOKING_MANAGER(EnumSet.of(Permission.DASHBOARD, Permission.CUSTOMER_READ,
                Permission.BOOKING_READ, Permission.BOOKING_WRITE, Permission.RECONCILE)),
        FINANCE_MANAGER(EnumSet.of(Permission.DASHBOARD, Permission.BOOKING_READ, Permission.FINANCE_READ,
                Permission.FINANCE_PROPOSE, Permission.FINANCE_APPROVE)),
        CUSTOMER_SUPPORT(EnumSet.of(Permission.CUSTOMER_READ, Permission.CUSTOMER_WRITE, Permission.BOOKING_READ)),
        EMPLOYEE(EnumSet.of(Permission.STAFF_READ)),
        AUDITOR(EnumSet.of(Permission.DASHBOARD, Permission.AUDIT, Permission.FINANCE_READ));

        final Set<Permission> permissions;
        Role(Set<Permission> permissions) { this.permissions = Set.copyOf(permissions); }
    }

    private final JdbcTemplate jdbc;
    private final boolean nonproduction;

    public AdminAccess(JdbcTemplate jdbc, Environment environment) {
        this.jdbc = jdbc;
        nonproduction = environment.acceptsProfiles(Profiles.of("(test | dev) & !prod & !production"));
    }

    public boolean allowed(String name) {
        return nonproduction && permissions(actor()).contains(Permission.valueOf(name));
    }

    public long require(Permission permission) {
        if (!allowed(permission.name())) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        return actor();
    }

    private static long actor() {
        var principal = SecurityContextHolder.getContext().getAuthentication();
        return principal instanceof JwtAuthenticationToken jwt ? Long.parseLong(jwt.getName()) : -1;
    }

    public Set<Permission> permissions(long user) {
        var role = jdbc.query("""
                SELECT s.role FROM staff_members s JOIN users u ON u.id=s.user_id
                WHERE s.user_id=? AND s.active AND u.account_state='ACTIVE' AND u.email_verified_at IS NOT NULL
                """, (rs, row) -> Role.valueOf(rs.getString(1)), user).stream().findFirst().orElse(null);
        if (role == null) return Set.of();
        var result = EnumSet.noneOf(Permission.class);
        result.addAll(role.permissions);
        jdbc.query("""
                SELECT permission FROM staff_permissions WHERE user_id=?
                UNION SELECT p.permission FROM staff_group_members m JOIN staff_group_permissions p
                ON p.group_id=m.group_id WHERE m.user_id=?
                """, (rs, row) -> Permission.valueOf(rs.getString(1)), user, user).stream()
                .filter(permission -> permission != Permission.STAFF_MANAGE).forEach(result::add);
        return result;
    }
}
