CREATE TABLE otp_challenges (
    email VARCHAR(254) PRIMARY KEY,
    code_hash VARCHAR(100) NOT NULL,
    issued_at TIMESTAMP WITH TIME ZONE NOT NULL,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    attempts INTEGER NOT NULL DEFAULT 0 CHECK (attempts BETWEEN 0 AND 3)
);

CREATE INDEX idx_otp_challenges_expires_at ON otp_challenges(expires_at);
