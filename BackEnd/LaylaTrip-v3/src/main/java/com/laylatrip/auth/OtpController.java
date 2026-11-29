package com.laylatrip.auth;

import com.laylatrip.notification.MailSupport;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.util.Locale;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/**
 * Registration OTP controller backed by persistent otp_challenges storage
 * (7 numeric digits, 60-second expiry/cooldown, max 3 failed attempts).
 */
@RestController
@RequestMapping("/api/v1/auth/otp")
public class OtpController {

    private final boolean enabled;
    private final MailSupport mail;
    private final PasswordEncoder encoder;
    private final OtpChallengeRepository challenges;
    private final SecureRandom rng = new SecureRandom();

    public OtpController(
            @Value("${LAYLA_OTP_ENABLED:${app.otp.required:false}}") boolean enabled,
            MailSupport mail,
            PasswordEncoder encoder,
            OtpChallengeRepository challenges) {
        this.enabled = enabled;
        this.mail = mail;
        this.encoder = encoder;
        this.challenges = challenges;
    }

    @GetMapping("/status")
    public Map<String, Boolean> status() {
        return Map.of("enabled", enabled, "ready", mail.ready());
    }

    private String normalizeEmail(String raw) {
        String e = raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT);
        if (e.length() > 254 || !e.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid email");
        }
        return e;
    }

    @PostMapping("/send")
    @Transactional
    public Map<String, Boolean> send(@RequestBody Map<String, String> req) {
        if (!enabled || !mail.ready()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Email verification unavailable");
        }
        String email = normalizeEmail(req.get("email"));
        OffsetDateTime now = OffsetDateTime.now();
        challenges.deleteExpired(now);

        var existing = challenges.findById(email);
        if (existing.isPresent() && existing.get().getExpiresAt().isAfter(now)) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Try again later");
        }

        String code = String.format(Locale.ROOT, "%07d", rng.nextInt(10000000));
        OtpChallenge challenge = new OtpChallenge(email, encoder.encode(code), now, now.plusSeconds(60));
        challenges.saveAndFlush(challenge);

        try {
            mail.send(email, "LaylaTrip verification code", "Your code: " + code + ". Valid for 1 minute. Never share it.");
        } catch (Exception ex) {
            challenges.deleteById(email);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Email delivery unavailable");
        }
        return Map.of("sent", true);
    }

    @Transactional(noRollbackFor = ResponseStatusException.class)
    public void verify(String raw, String code) {
        verifyInternal(raw, code, true);
    }

    @Transactional(noRollbackFor = ResponseStatusException.class)
    public void checkWithoutConsuming(String raw, String code) {
        verifyInternal(raw, code, false);
    }

    private void verifyInternal(String raw, String code, boolean consume) {
        if (!enabled) {
            return;
        }
        String email = normalizeEmail(raw);
        OffsetDateTime now = OffsetDateTime.now();
        OtpChallenge challenge = challenges.findById(email).orElse(null);

        if (challenge == null || !challenge.getExpiresAt().isAfter(now) || challenge.getAttempts() >= 3) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request a new verification code");
        }

        if (code == null || !code.matches("[0-9]{7}") || !encoder.matches(code, challenge.getCodeHash())) {
            challenge.incrementAttempts();
            challenges.saveAndFlush(challenge);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid verification code");
        }

        if (consume) {
            challenges.deleteById(email);
        }
    }
}
