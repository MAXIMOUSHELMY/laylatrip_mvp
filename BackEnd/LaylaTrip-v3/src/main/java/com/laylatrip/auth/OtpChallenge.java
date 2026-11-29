package com.laylatrip.auth;

import jakarta.persistence.*;
import java.time.OffsetDateTime;

@Entity
@Table(name = "otp_challenges")
public class OtpChallenge {

    @Id
    @Column(length = 254, nullable = false)
    private String email;

    @Column(name = "code_hash", length = 100, nullable = false)
    private String codeHash;

    @Column(name = "issued_at", nullable = false)
    private OffsetDateTime issuedAt;

    @Column(name = "expires_at", nullable = false)
    private OffsetDateTime expiresAt;

    @Column(nullable = false)
    private int attempts;

    protected OtpChallenge() {}

    public OtpChallenge(String email, String codeHash, OffsetDateTime issuedAt, OffsetDateTime expiresAt) {
        this.email = email;
        this.codeHash = codeHash;
        this.issuedAt = issuedAt;
        this.expiresAt = expiresAt;
        this.attempts = 0;
    }

    public String getEmail() { return email; }
    public String getCodeHash() { return codeHash; }
    public OffsetDateTime getIssuedAt() { return issuedAt; }
    public OffsetDateTime getExpiresAt() { return expiresAt; }
    public int getAttempts() { return attempts; }
    public void incrementAttempts() { this.attempts++; }
}
