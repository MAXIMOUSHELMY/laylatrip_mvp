package LaylaTrip.payment.workflow;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

@RestController
@RequestMapping("/api/payments/webhooks")
class SandboxWebhookController {
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger(SandboxWebhookController.class);
    private final PaymentWorkflow payments;
    private final ObjectMapper json;
    private final byte[] secret;

    SandboxWebhookController(PaymentWorkflow payments, ObjectMapper json,
            @Value("${app.payment.webhook-key:}") String secret) {
        this.payments = payments;
        this.json = json;
        this.secret = secret.isBlank() ? new byte[0] : Base64.getDecoder().decode(secret);
        if (this.secret.length > 0 && this.secret.length < 32) {
            throw new IllegalArgumentException("Invalid sandbox webhook key configuration");
        }
    }

    @PostMapping(value = "/sandbox", consumes = "application/json")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void receive(@RequestHeader("X-Sandbox-Timestamp") String timestamp,
                 @RequestHeader("X-Sandbox-Signature") String signature, jakarta.servlet.http.HttpServletRequest request)
            throws java.io.IOException {
        if (secret.length == 0) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
        byte[] body = request.getInputStream().readNBytes(4097);
        if (body.length > 4096) throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE);
        verify(timestamp, signature, body);
        final Event event;
        try {
            var document = json.readTree(body);
            if (!document.isObject() || document.size() != 6) throw new IllegalArgumentException();
            event = json.treeToValue(document, Event.class);
            if (event.eventId() == null || !event.eventId().matches("[A-Za-z0-9_-]{1,80}")
                    || event.bookingId() <= 0 || event.reference() == null || event.reference().length() > 100
                    || event.amount() == null || event.currency() == null || event.outcome() == null) {
                throw new IllegalArgumentException();
            }
        } catch (RuntimeException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid sandbox event");
        }
        payments.webhook(event.eventId(), digest(body), event.bookingId(), event.reference(), event.amount(),
                event.currency(), event.outcome());
    }

    private void verify(String timestamp, String signature, byte[] body) {
        long now = Instant.now().getEpochSecond();
        try {
            long sent = Long.parseLong(timestamp);
            if (sent < now - 300 || sent > now + 300 || !signature.matches("[a-fA-F0-9]{64}")) {
                throw new IllegalArgumentException();
            }
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            mac.update((timestamp + ".").getBytes(StandardCharsets.US_ASCII));
            if (!MessageDigest.isEqual(mac.doFinal(body), HexFormat.of().parseHex(signature))) {
                throw new IllegalArgumentException();
            }
        } catch (IllegalArgumentException ex) {
            LOG.warn("security_event=sandbox_webhook_authentication_rejected");
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Webhook authentication failed");
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Webhook verification unavailable");
        }
    }

    private static byte[] digest(byte[] body) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(body);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Webhook digest unavailable");
        }
    }

    record Event(String eventId, long bookingId, String reference, BigDecimal amount, String currency,
                 PaymentGateway.Outcome outcome) {}
}
