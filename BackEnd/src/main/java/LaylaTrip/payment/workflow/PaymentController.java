package LaylaTrip.payment.workflow;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

@RestController
@RequestMapping("/api")
class PaymentController {
    private final PaymentWorkflow payments;

    PaymentController(PaymentWorkflow payments) {
        this.payments = payments;
    }

    record Command(@NotNull @DecimalMin("0.01") @Digits(integer=10,fraction=2) BigDecimal amount,
                   @NotBlank @Pattern(regexp="[A-Z]{3}") String currency, Boolean simulateFailure) {
        @com.fasterxml.jackson.annotation.JsonAnySetter
        void rejectUnknown(String field, Object value) { throw new IllegalArgumentException("Invalid payment input"); }
    }

    @PostMapping("/bookings/{id}/payments/intent")
    PaymentWorkflow.PaymentView intent(@AuthenticationPrincipal Jwt jwt, @PathVariable("id") long id,
            @RequestHeader("Idempotency-Key") String key, @Valid @RequestBody Command command) {
        return payments.intent(user(jwt), id, key, command.amount(), command.currency());
    }

    @GetMapping("/bookings/{id}/payments")
    PaymentWorkflow.PaymentView detail(@AuthenticationPrincipal Jwt jwt, @PathVariable("id") long id) {
        return payments.detail(user(jwt), id);
    }

    @GetMapping("/bookings/{id}/payments/history")
    List<PaymentWorkflow.Event> history(@AuthenticationPrincipal Jwt jwt, @PathVariable("id") long id) {
        return payments.history(user(jwt), id);
    }

    @PostMapping("/bookings/{id}/payments/{operation:authorize|capture|void|refund}")
    PaymentWorkflow.PaymentView change(@AuthenticationPrincipal Jwt jwt, @PathVariable("id") long id,
            @PathVariable("operation") String operation, @RequestHeader("Idempotency-Key") String key,
            @Valid @RequestBody Command command) {
        return payments.change(user(jwt), id, operation.toUpperCase(Locale.ROOT), key, command.amount(),
                command.currency(), Boolean.TRUE.equals(command.simulateFailure()));
    }

    @PostMapping("/bookings/{id}/payments/reconcile")
    PaymentWorkflow.PaymentView reconcile(@AuthenticationPrincipal Jwt jwt, @PathVariable("id") long id) {
        return payments.reconcile(user(jwt), id);
    }

    private static long user(Jwt jwt) { return Long.parseLong(jwt.getSubject()); }
}
