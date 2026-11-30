package LaylaTrip.traveler.controller;

import LaylaTrip.traveler.service.PassportMaintenance;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/admin/travelers/passports")
class PassportMaintenanceController {
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger(PassportMaintenanceController.class);
    private final PassportMaintenance maintenance;

    PassportMaintenanceController(PassportMaintenance maintenance) { this.maintenance = maintenance; }

    @PostMapping("/migrate")
    @org.springframework.security.access.prepost.PreAuthorize("@adminAccess.allowed('PASSPORT_MAINTENANCE')")
    Map<String, Integer> migrate() {
        int processed = maintenance.migrate(100);
        LOG.info("security_event=passport_maintenance_completed processed={}", processed);
        return Map.of("processed", processed);
    }
}
