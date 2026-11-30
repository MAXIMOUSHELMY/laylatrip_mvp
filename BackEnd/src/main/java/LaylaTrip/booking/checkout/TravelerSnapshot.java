package LaylaTrip.booking.checkout;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;

@Component
final class TravelerSnapshot {
    private final String keyId;
    private final SecretKeySpec key;
    private final SecureRandom random = new SecureRandom();

    TravelerSnapshot(@Value("${app.booking.snapshot-key:}") String encodedKey,
            @Value("${app.booking.snapshot-key-id:}") String keyId) {
        byte[] bytes = encodedKey.isBlank() ? new byte[0] : Base64.getDecoder().decode(encodedKey);
        if (bytes.length != 0 && (bytes.length != 32 || !keyId.matches("[a-zA-Z0-9_-]{1,64}"))) {
            throw new IllegalStateException("Invalid booking snapshot configuration");
        }
        this.key = bytes.length == 0 ? null : new SecretKeySpec(bytes, "AES");
        this.keyId = keyId;
    }

    String keyId() { return keyId; }

    byte[] encrypt(long user, String requestKey, byte[] plaintext) {
        if (key == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Booking snapshot key unavailable");
        }
        byte[] nonce = new byte[12];
        random.nextBytes(nonce);
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(128, nonce));
            cipher.updateAAD((user + ":" + requestKey).getBytes(StandardCharsets.UTF_8));
            byte[] encrypted = cipher.doFinal(plaintext);
            return ByteBuffer.allocate(nonce.length + encrypted.length).put(nonce).put(encrypted).array();
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Could not protect traveler snapshot");
        }
    }
}
