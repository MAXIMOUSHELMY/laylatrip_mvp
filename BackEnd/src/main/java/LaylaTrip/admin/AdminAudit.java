package LaylaTrip.admin;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
class AdminAudit {
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger(AdminAudit.class);
    private final JdbcTemplate jdbc;
    AdminAudit(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    void record(long actor, String action, String type, long id) {
        jdbc.update("INSERT INTO admin_audit(actor,action,subject_type,subject_id) VALUES (?,?,?,?)",
                actor, action, type, id);
        if (action.startsWith("STAFF_") || action.endsWith("UNKNOWN")) {
            LOG.warn("security_event=privileged_admin_action actor_id={} action={} subject_type={} subject_id={}",
                    actor, action, type, id);
        }
    }
}
