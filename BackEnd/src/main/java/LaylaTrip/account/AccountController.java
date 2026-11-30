package LaylaTrip.account;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
class AccountController {
    private final AccountManagement accounts;
    private final AccountSessions sessions;

    AccountController(AccountManagement accounts, AccountSessions sessions) {
        this.accounts = accounts;
        this.sessions = sessions;
    }

    record Address(@NotBlank @Email @Size(max=255) String email) {}
    record Code(@NotNull @Pattern(regexp="[0-9]{7}") String code) {}
    record Reset(@NotBlank @Email @Size(max=255) String email,
                 @NotNull @Pattern(regexp="[0-9]{7}") String code,
                 @NotBlank @Size(min=8,max=72) String password) {}
    record Password(@NotBlank @Size(max=72) String current, @NotBlank @Size(min=8,max=72) String replacement) {}
    record Secret(@NotBlank @Size(max=72) String password) {}
    record ChangeAddress(@NotBlank @Email @Size(max=255) String email,
                         @NotBlank @Size(max=72) String password) {}
    record VerifyAddress(@NotBlank @Email @Size(max=255) String email,
                         @NotNull @Pattern(regexp="[0-9]{7}") String code) {}
    record Update(@NotBlank @Size(max=150) String name, @Size(max=20) String phone,
                  @NotNull @Pattern(regexp="en|ar") String locale, @NotNull Boolean checkoutReminders) {}

    @GetMapping("/account/profile")
    AccountManagement.Profile profile(@AuthenticationPrincipal Jwt jwt) { return accounts.profile(user(jwt)); }

    @PutMapping("/account/profile")
    AccountManagement.Profile update(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody Update body) {
        return accounts.profile(user(jwt), body.name(), body.phone(), body.locale(), body.checkoutReminders());
    }

    @GetMapping("/account/security-history")
    List<AccountManagement.Event> history(@AuthenticationPrincipal Jwt jwt) { return accounts.history(user(jwt)); }

    @PostMapping("/account/verification/request") @ResponseStatus(HttpStatus.ACCEPTED)
    void issue(@AuthenticationPrincipal Jwt jwt, HttpServletRequest request) {
        accounts.issueActivation(user(jwt), request.getRemoteAddr());
    }

    @PostMapping("/account/verification/confirm") @ResponseStatus(HttpStatus.NO_CONTENT)
    void activate(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody Code body) {
        verified(accounts.activate(user(jwt), body.code()));
    }

    @PostMapping("/auth/password-reset/request") @ResponseStatus(HttpStatus.ACCEPTED)
    void issueReset(@Valid @RequestBody Address body, HttpServletRequest request) {
        accounts.issueReset(body.email(), request.getRemoteAddr());
    }

    @PostMapping("/auth/password-reset/confirm") @ResponseStatus(HttpStatus.NO_CONTENT)
    void reset(@Valid @RequestBody Reset body) { verified(accounts.reset(body.email(), body.code(), body.password())); }

    @PostMapping("/account/password") @ResponseStatus(HttpStatus.NO_CONTENT)
    void password(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody Password body) {
        accounts.password(user(jwt), body.current(), body.replacement());
    }

    @PostMapping("/account/email/request") @ResponseStatus(HttpStatus.ACCEPTED)
    void issueEmail(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ChangeAddress body, HttpServletRequest request) {
        accounts.issueEmailChange(user(jwt), body.password(), body.email(), request.getRemoteAddr());
    }

    @PostMapping("/account/email/confirm") @ResponseStatus(HttpStatus.NO_CONTENT)
    void email(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody VerifyAddress body) {
        verified(accounts.changeEmail(user(jwt), body.email(), body.code()));
    }

    @PostMapping("/account/deactivate") @ResponseStatus(HttpStatus.NO_CONTENT)
    void deactivate(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody Secret body) {
        accounts.deactivate(user(jwt), body.password());
    }

    @PostMapping("/auth/logout") @ResponseStatus(HttpStatus.NO_CONTENT)
    void logout(@AuthenticationPrincipal Jwt jwt) {
        sessions.revoke(user(jwt), UUID.fromString(jwt.getClaimAsString("sid")));
        sessions.event(user(jwt), "LOGOUT");
    }

    private static long user(Jwt jwt) { return Long.parseLong(jwt.getSubject()); }
    private static void verified(boolean valid) {
        if (!valid) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid or expired challenge");
    }
}
