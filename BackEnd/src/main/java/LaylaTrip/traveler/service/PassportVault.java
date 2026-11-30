package LaylaTrip.traveler.service;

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
import java.util.Arrays;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

@Component
public class PassportVault {
    private final String active;
    private final Map<String, SecretKeySpec> keys;
    private final SecureRandom random = new SecureRandom();

    public PassportVault(@Value("${app.passport.active-key:}") String active,
                         @Value("${app.passport.keyring:}") String keyring) {
        this.active = active;
        var entries = new HashMap<String, SecretKeySpec>();
        try {
            if (!keyring.isBlank()) {
                for (String entry : keyring.split(",", -1)) {
                    var parts = entry.split(":", 2);
                    if (parts.length != 2 || !parts[0].matches("[A-Za-z0-9_-]{1,64}")) throw new IllegalArgumentException();
                    var bytes = Base64.getDecoder().decode(parts[1]);
                    if (bytes.length != 32 || entries.putIfAbsent(parts[0], new SecretKeySpec(bytes, "AES")) != null) {
                        throw new IllegalArgumentException();
                    }
                    Arrays.fill(bytes, (byte) 0);
                }
            }
            if ((!active.isBlank() || !entries.isEmpty()) && !entries.containsKey(active)) throw new IllegalArgumentException();
        } catch (IllegalArgumentException ex) {
            throw new IllegalStateException("Invalid passport vault configuration");
        }
        keys = Map.copyOf(entries);
    }

    public record Envelope(String keyId, byte[] ciphertext) {}

    public String activeKey() {
        if (!keys.containsKey(active)) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Passport vault unavailable");
        return active;
    }

    public Envelope seal(long user, long traveler, String value) {
        if (value == null || value.isBlank()) return new Envelope(null, null);
        byte[] plaintext = value.trim().getBytes(StandardCharsets.UTF_8);
        try {
            return sealBytes(user, traveler, plaintext);
        } finally {
            Arrays.fill(plaintext, (byte) 0);
        }
    }

    public Envelope rotate(long user, long traveler, String keyId, byte[] payload) {
        if (payload.length < 28) throw new IllegalStateException("Invalid passport envelope");
        byte[] nonce = Arrays.copyOfRange(payload, 0, 12);
        byte[] plaintext = transform(Cipher.DECRYPT_MODE, keyId, user, traveler, nonce,
                Arrays.copyOfRange(payload, 12, payload.length));
        try {
            return sealBytes(user, traveler, plaintext);
        } finally {
            Arrays.fill(plaintext, (byte) 0);
        }
    }

    private Envelope sealBytes(long user, long traveler, byte[] plaintext) {
        String keyId = activeKey();
        byte[] nonce = new byte[12];
        random.nextBytes(nonce);
        byte[] ciphertext = transform(Cipher.ENCRYPT_MODE, keyId, user, traveler, nonce, plaintext);
        return new Envelope(keyId, ByteBuffer.allocate(nonce.length + ciphertext.length).put(nonce).put(ciphertext).array());
    }

    private byte[] transform(int mode, String keyId, long user, long traveler, byte[] nonce, byte[] value) {
        SecretKeySpec key = keys.get(keyId);
        if (key == null) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Passport key unavailable");
        try {
            var cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(mode, key, new GCMParameterSpec(128, nonce));
            cipher.updateAAD(ByteBuffer.allocate(17).put((byte) 1).putLong(user).putLong(traveler).array());
            return cipher.doFinal(value);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Passport envelope cannot be authenticated");
        }
    }
}
