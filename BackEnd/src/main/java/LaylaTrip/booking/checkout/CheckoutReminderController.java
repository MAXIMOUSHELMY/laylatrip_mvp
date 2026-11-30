package LaylaTrip.booking.checkout;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/checkouts")
class CheckoutReminderController {
    private final CheckoutReminders checkout;

    CheckoutReminderController(CheckoutReminders checkout) { this.checkout = checkout; }

    record Selection(@NotNull @Pattern(regexp="FLIGHT|HOTEL") String kind,
                     @Size(max=20000) String offerReference, UUID prebookSessionId) {}
    record ResumeToken(@NotNull @Size(max=43) String token) {
        @Override public String toString() { return "ResumeToken[redacted]"; }
    }

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    CheckoutReminders.Checkout start(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody Selection body) {
        return checkout.start(user(jwt), body.kind(), body.offerReference(), body.prebookSessionId());
    }

    @PostMapping("/resume")
    CheckoutReminders.Resume resume(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ResumeToken body) {
        return checkout.resume(user(jwt), body.token());
    }

    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    void cancel(@AuthenticationPrincipal Jwt jwt, @PathVariable("id") UUID id) { checkout.cancel(user(jwt), id); }

    @PostMapping("/unsubscribe") @ResponseStatus(HttpStatus.NO_CONTENT)
    void unsubscribe(@AuthenticationPrincipal Jwt jwt) { checkout.unsubscribe(user(jwt)); }

    private static long user(Jwt jwt) { return Long.parseLong(jwt.getSubject()); }
}
