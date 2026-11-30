package LaylaTrip.admin;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

@RestController
@Validated
@RequestMapping("/api/admin")
class AdminController {
    private final StaffService staff;
    private final AdminDirectory directory;
    private final AdminOperations operations;
    AdminController(StaffService staff, AdminDirectory directory, AdminOperations operations) {
        this.staff=staff;this.directory=directory;this.operations=operations;
    }

    record Staff(@Positive long userId, @NotNull AdminAccess.Role role, @Positive Long departmentId) {}
    record Change(@NotNull AdminAccess.Role role, @NotNull Boolean active, @Positive Long departmentId) {}
    record Grants(@NotNull @Size(max=15) Set<AdminAccess.@NotNull Permission> permissions,
                  @NotNull @Size(max=30) Set<@Positive Long> groups) {}
    record Group(@NotBlank @Size(max=100) String name, @NotNull @Size(max=15) Set<AdminAccess.@NotNull Permission> permissions) {}
    record Department(@NotBlank @Size(max=100) String name, @NotNull Boolean active) {}
    record Note(@NotBlank @Size(max=2000) String body) {}
    record Assignment(@Positive long assignee) {}
    record Status(@NotNull Boolean suspended) {}
    record FinancialRule(@Pattern(regexp="FLIGHT|HOTEL") @NotNull String kind,
                         @Pattern(regexp="[A-Z]{3}") @NotNull String currency,
                         @NotNull BigDecimal fixed, @NotNull BigDecimal percentage,
                         @NotNull BigDecimal fee, @NotNull BigDecimal discount) {}
    record Refund(@NotNull @DecimalMin("0.01") @Digits(integer=10,fraction=2) BigDecimal amount,
                  @NotNull @Pattern(regexp="[A-Z]{3}") String currency) {}
    record Cancellation(@NotBlank @Size(max=200) String quote, Boolean acceptPossibleHotelCharges) {}

    @GetMapping("/dashboard/{metric}")
    @PreAuthorize("@adminAccess.allowed('DASHBOARD')")
    public Object metrics(@PathVariable AdminDirectory.Metric metric, @RequestParam @org.springframework.format.annotation.DateTimeFormat(iso=org.springframework.format.annotation.DateTimeFormat.ISO.DATE) LocalDate from, @RequestParam @org.springframework.format.annotation.DateTimeFormat(iso=org.springframework.format.annotation.DateTimeFormat.ISO.DATE) LocalDate to, @RequestParam(defaultValue="") String filter, @RequestParam(defaultValue="true") boolean descending, @RequestParam(defaultValue="25") @Min(1) @Max(100) int limit,
                    @RequestParam(defaultValue="0") @Min(0) @Max(10000) int offset) {
        return directory.metric(metric,from,to,filter,descending,limit,offset);
    }

    @GetMapping("/audit")
    @PreAuthorize("@adminAccess.allowed('AUDIT')")
    public Object audit(@RequestParam @org.springframework.format.annotation.DateTimeFormat(iso=org.springframework.format.annotation.DateTimeFormat.ISO.DATE) LocalDate from, @RequestParam @org.springframework.format.annotation.DateTimeFormat(iso=org.springframework.format.annotation.DateTimeFormat.ISO.DATE) LocalDate to, @RequestParam(defaultValue="") String action, @RequestParam(defaultValue="25") @Min(1) @Max(100) int limit,
                    @RequestParam(defaultValue="0") @Min(0) @Max(10000) int offset) {
        return directory.audit(from,to,action,limit,offset);
    }

    @GetMapping("/employees")
    @PreAuthorize("@adminAccess.allowed('STAFF_READ')")
    public Object employees(@RequestParam(defaultValue="") String search, @RequestParam(defaultValue="") String role, @RequestParam(required=false) Boolean active, @RequestParam(defaultValue="25") @Min(1) @Max(100) int limit,
                    @RequestParam(defaultValue="0") @Min(0) @Max(10000) int offset) {
        return staff.list(search,role,active,limit,offset);
    }

    @PostMapping("/employees/invite")
    @PreAuthorize("@adminAccess.allowed('STAFF_MANAGE')")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void invite(@Valid @RequestBody Staff body) {
        staff.invite(body.userId(),body.role(),body.departmentId());
    }

    @PutMapping("/employees/{id}")
    @PreAuthorize("@adminAccess.allowed('STAFF_MANAGE')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void employee(@PathVariable long id,@Valid @RequestBody Change body) {
        staff.change(id,body.role(),body.active(),body.departmentId());
    }

    @PutMapping("/employees/{id}/permissions")
    @PreAuthorize("@adminAccess.allowed('STAFF_MANAGE')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void grant(@PathVariable long id,@Valid @RequestBody Grants body) {
        staff.grant(id,body.permissions(),body.groups());
    }

    @PostMapping("/permission-groups")
    @PreAuthorize("@adminAccess.allowed('STAFF_MANAGE')")
    public Object group(@Valid @RequestBody Group body) {
        return Map.of("id",staff.group(body.name(),body.permissions()));
    }

    @GetMapping("/departments")
    @PreAuthorize("@adminAccess.allowed('STAFF_READ')")
    public Object departments() {
        return staff.directory();
    }

    @PostMapping("/departments")
    @PreAuthorize("@adminAccess.allowed('STAFF_MANAGE')")
    public Object createDepartment(@Valid @RequestBody Department body) {
        return Map.of("id",staff.department(body.name(),null,body.active()));
    }

    @PutMapping("/departments/{id}")
    @PreAuthorize("@adminAccess.allowed('STAFF_MANAGE')")
    public Object updateDepartment(@PathVariable long id,@Valid @RequestBody Department body) {
        return Map.of("id",staff.department(body.name(),id,body.active()));
    }

    @GetMapping("/customers")
    @PreAuthorize("@adminAccess.allowed('CUSTOMER_READ')")
    public Object customers(@RequestParam(defaultValue="") String search,@RequestParam(defaultValue="") String state,@RequestParam(defaultValue="true") boolean descending,@RequestParam(defaultValue="25") @Min(1) @Max(100) int limit,
                    @RequestParam(defaultValue="0") @Min(0) @Max(10000) int offset) {
        return directory.customers(search,state,descending,limit,offset);
    }

    @GetMapping("/customers/{id}")
    @PreAuthorize("@adminAccess.allowed('CUSTOMER_READ')")
    public Object customer(@PathVariable long id) {
        return directory.customer(id);
    }

    @PutMapping("/customers/{id}/status")
    @PreAuthorize("@adminAccess.allowed('CUSTOMER_WRITE')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void status(@PathVariable long id,@Valid @RequestBody Status body) {
        directory.suspend(id,body.suspended());
    }

    @GetMapping("/customers/{id}/{type:payments|refunds}")
    @PreAuthorize("@adminAccess.allowed('FINANCE_READ')")
    public Object customerFinance(@PathVariable long id,@PathVariable String type,@RequestParam(defaultValue="25") @Min(1) @Max(100) int limit,
                    @RequestParam(defaultValue="0") @Min(0) @Max(10000) int offset) {
        return directory.customerFinance(id,"refunds".equals(type),limit,offset);
    }

    @GetMapping("/bookings")
    @PreAuthorize("@adminAccess.allowed('BOOKING_READ')")
    public Object bookings(@RequestParam(required=false) Long customerId,@RequestParam(defaultValue="") String kind,@RequestParam(defaultValue="") String status,@RequestParam @org.springframework.format.annotation.DateTimeFormat(iso=org.springframework.format.annotation.DateTimeFormat.ISO.DATE) LocalDate from,@RequestParam @org.springframework.format.annotation.DateTimeFormat(iso=org.springframework.format.annotation.DateTimeFormat.ISO.DATE) LocalDate to,@RequestParam(defaultValue="true") boolean descending,@RequestParam(defaultValue="25") @Min(1) @Max(100) int limit,
                    @RequestParam(defaultValue="0") @Min(0) @Max(10000) int offset) {
        return directory.bookings(customerId,kind,status,from,to,descending,limit,offset);
    }

    @GetMapping("/bookings/{id}")
    @PreAuthorize("@adminAccess.allowed('BOOKING_READ')")
    public Object booking(@PathVariable long id) {
        return directory.booking(id);
    }

    @GetMapping("/bookings/{id}/history")
    @PreAuthorize("@adminAccess.allowed('BOOKING_READ')")
    public Object history(@PathVariable long id,@RequestParam(defaultValue="25") @Min(1) @Max(100) int limit,
                    @RequestParam(defaultValue="0") @Min(0) @Max(10000) int offset) {
        return directory.bookingHistory(id,limit,offset);
    }

    @GetMapping("/bookings/{id}/attempts")
    @PreAuthorize("@adminAccess.allowed('RECONCILE')")
    public Object attempts(@PathVariable long id,@RequestParam(defaultValue="25") @Min(1) @Max(100) int limit,
                    @RequestParam(defaultValue="0") @Min(0) @Max(10000) int offset) {
        return directory.attemptHistory(id,limit,offset);
    }

    @PutMapping("/bookings/{id}/assignment")
    @PreAuthorize("@adminAccess.allowed('BOOKING_WRITE')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void assign(@PathVariable long id,@Valid @RequestBody Assignment body) {
        directory.assign(id,body.assignee());
    }

    @PostMapping("/bookings/{id}/reconcile")
    @PreAuthorize("@adminAccess.allowed('RECONCILE')")
    public Object reconcile(@PathVariable long id) {
        return operations.reconcile(id);
    }

    @GetMapping("/{scope:customers|bookings}/{id}/notes")
    @PreAuthorize("@adminAccess.allowed('CUSTOMER_READ') or @adminAccess.allowed('BOOKING_READ')")
    public Object notes(@PathVariable String scope,@PathVariable long id,@RequestParam(defaultValue="25") @Min(1) @Max(100) int limit,
                    @RequestParam(defaultValue="0") @Min(0) @Max(10000) int offset) {
        return directory.notes("bookings".equals(scope),id,limit,offset);
    }

    @PostMapping("/{scope:customers|bookings}/{id}/notes")
    @PreAuthorize("@adminAccess.allowed('CUSTOMER_WRITE') or @adminAccess.allowed('BOOKING_WRITE')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void note(@PathVariable String scope,@PathVariable long id,@Valid @RequestBody Note body) {
        directory.note("bookings".equals(scope),id,body.body());
    }

    @PostMapping("/bookings/{id}/refund-requests")
    @PreAuthorize("@adminAccess.allowed('FINANCE_PROPOSE')")
    public Object refund(@PathVariable long id,@Valid @RequestBody Refund body) {
        return Map.of("id",operations.request(id,"REFUND",body.amount(),body.currency(),null,null));
    }

    @PostMapping("/bookings/{id}/cancellation-requests")
    @PreAuthorize("@adminAccess.allowed('BOOKING_WRITE')")
    public Object cancellation(@PathVariable long id,@Valid @RequestBody Cancellation body) {
        return Map.of("id",operations.request(id,"CANCEL",null,null,body.quote(),body.acceptPossibleHotelCharges()));
    }

    @GetMapping("/bookings/{id}/requests")
    @PreAuthorize("@adminAccess.allowed('FINANCE_READ') or @adminAccess.allowed('BOOKING_READ')")
    public Object requests(@PathVariable long id,@RequestParam @Pattern(regexp="REFUND|CANCEL") String kind,@RequestParam(defaultValue="25") @Min(1) @Max(100) int limit,
                    @RequestParam(defaultValue="0") @Min(0) @Max(10000) int offset) {
        return operations.requests(id,kind,limit,offset);
    }

    @PostMapping("/booking-requests/{id}/approve")
    @PreAuthorize("@adminAccess.allowed('FINANCE_APPROVE') or @adminAccess.allowed('BOOKING_WRITE')")
    public Object approve(@PathVariable long id) {
        return operations.approve(id);
    }

    @GetMapping("/finance")
    @PreAuthorize("@adminAccess.allowed('FINANCE_READ')")
    public Object finance(@RequestParam(required=false) @org.springframework.format.annotation.DateTimeFormat(iso=org.springframework.format.annotation.DateTimeFormat.ISO.DATE) LocalDate from,
                          @RequestParam(required=false) @org.springframework.format.annotation.DateTimeFormat(iso=org.springframework.format.annotation.DateTimeFormat.ISO.DATE) LocalDate to,
                          @RequestParam(required=false) @Pattern(regexp="[A-Z]{3}") String currency) {
        return operations.financeReport(from,to,currency);
    }

    @GetMapping("/finance/commissions")
    @PreAuthorize("@adminAccess.allowed('FINANCE_READ')")
    public Object commissions(@RequestParam @org.springframework.format.annotation.DateTimeFormat(iso=org.springframework.format.annotation.DateTimeFormat.ISO.DATE) LocalDate from,@RequestParam @org.springframework.format.annotation.DateTimeFormat(iso=org.springframework.format.annotation.DateTimeFormat.ISO.DATE) LocalDate to,@RequestParam(defaultValue="") String currency,@RequestParam(defaultValue="25") @Min(1) @Max(100) int limit,
                    @RequestParam(defaultValue="0") @Min(0) @Max(10000) int offset) {
        return operations.commissions(from,to,currency,limit,offset);
    }

    @GetMapping("/finance/rules")
    @PreAuthorize("@adminAccess.allowed('FINANCE_READ')")
    public Object rules(@RequestParam(defaultValue="") String kind,@RequestParam(defaultValue="") String currency,@RequestParam(defaultValue="25") @Min(1) @Max(100) int limit,
                    @RequestParam(defaultValue="0") @Min(0) @Max(10000) int offset) {
        return operations.rules(kind,currency,limit,offset);
    }

    @PostMapping("/finance/rules")
    @PreAuthorize("@adminAccess.allowed('FINANCE_PROPOSE')")
    public Object propose(@Valid @RequestBody FinancialRule body) {
        return Map.of("id",operations.propose(new AdminOperations.Rule(body.kind(),body.currency(),body.fixed(),body.percentage(),body.fee(),body.discount())));
    }

    @PostMapping("/finance/rules/{id}/approve")
    @PreAuthorize("@adminAccess.allowed('FINANCE_APPROVE')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void approveRule(@PathVariable long id) {
        operations.approveRule(id);
    }
}

@RestController
class StaffInvitationController {
    private final StaffService staff;
    StaffInvitationController(StaffService staff) { this.staff=staff; }
    record Invitation(@NotNull @Pattern(regexp="[A-Za-z0-9_-]{43}") String token) {
        @Override public String toString() { return "Invitation[redacted]"; }
    }
    @PostMapping("/api/staff/accept")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void accept(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody Invitation invitation) {
        staff.accept(Long.parseLong(jwt.getSubject()),invitation.token());
    }
}
