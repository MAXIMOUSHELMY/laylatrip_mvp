ALTER TABLE users ADD COLUMN email_verified_at TIMESTAMPTZ,
    ADD COLUMN account_state VARCHAR(20) NOT NULL DEFAULT 'LEGACY',
    ADD COLUMN locale VARCHAR(2) NOT NULL DEFAULT 'en',
    ADD COLUMN checkout_reminders BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE users ALTER COLUMN account_state SET DEFAULT 'PENDING';
ALTER TABLE users ADD CONSTRAINT ck_account_state CHECK (
    account_state IN ('LEGACY','PENDING','ACTIVE','DEACTIVATED')
    AND (account_state <> 'ACTIVE' OR email_verified_at IS NOT NULL)
);

CREATE TABLE account_sessions (
    id UUID PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id),
    expires_at TIMESTAMPTZ NOT NULL,
    revoked_at TIMESTAMPTZ
);
CREATE INDEX idx_account_sessions_user ON account_sessions(user_id);
CREATE TABLE account_refresh_tokens (
    digest BYTEA PRIMARY KEY,
    session_id UUID NOT NULL REFERENCES account_sessions(id),
    used_at TIMESTAMPTZ
);
CREATE TABLE account_security_events (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id),
    event_type VARCHAR(40) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_account_security_events ON account_security_events(user_id,id DESC);

CREATE TABLE otp_challenges (
    id UUID PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id),
    purpose VARCHAR(24) NOT NULL,
    recipient VARCHAR(255) NOT NULL,
    digest BYTEA NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    attempts INTEGER NOT NULL DEFAULT 0 CHECK (attempts BETWEEN 0 AND 3),
    consumed BOOLEAN NOT NULL DEFAULT FALSE,
    CHECK (expires_at = created_at + INTERVAL '60 seconds')
);
CREATE UNIQUE INDEX uq_otp_open ON otp_challenges(user_id,purpose) WHERE NOT consumed;
CREATE TABLE notification_rate_windows (
    scope VARCHAR(100) NOT NULL,
    window_start BIGINT NOT NULL,
    count INTEGER NOT NULL,
    PRIMARY KEY(scope,window_start)
);

CREATE TABLE email_outbox (
    id UUID PRIMARY KEY,
    dedupe_key VARCHAR(160) NOT NULL UNIQUE,
    payload BYTEA NOT NULL,
    template VARCHAR(40) NOT NULL,
    state VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    available_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    expires_at TIMESTAMPTZ,
    attempts INTEGER NOT NULL DEFAULT 0,
    otp_id UUID REFERENCES otp_challenges(id),
    lease_id UUID,
    CHECK(state IN ('PENDING','SENDING','SENT','FAILED','EXPIRED'))
);
CREATE INDEX idx_email_outbox_ready ON email_outbox(available_at) WHERE state IN ('PENDING','SENDING');

CREATE TABLE checkout_sessions (
    id UUID PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id),
    kind VARCHAR(6) NOT NULL CHECK(kind IN ('FLIGHT','HOTEL')),
    offer_reference TEXT,
    prebook_session UUID REFERENCES hotel_prebook_sessions(id),
    approved_amount NUMERIC(12,2) NOT NULL,
    currency CHAR(3) NOT NULL,
    state VARCHAR(12) NOT NULL DEFAULT 'OPEN' CHECK (state IN ('OPEN','COMPLETED','CANCELED')),
    created_at TIMESTAMPTZ NOT NULL,
    resume_digest BYTEA UNIQUE,
    resume_expires_at TIMESTAMPTZ,
    CHECK ((kind='FLIGHT' AND offer_reference IS NOT NULL AND prebook_session IS NULL)
        OR (kind='HOTEL' AND offer_reference IS NULL AND prebook_session IS NOT NULL))
);
CREATE UNIQUE INDEX uq_checkout_open_flight ON checkout_sessions(user_id, md5(offer_reference))
    WHERE state='OPEN' AND kind='FLIGHT';
CREATE UNIQUE INDEX uq_checkout_open_hotel ON checkout_sessions(user_id, prebook_session)
    WHERE state='OPEN' AND kind='HOTEL';
CREATE INDEX idx_checkout_open ON checkout_sessions(created_at) WHERE state='OPEN';
ALTER TABLE email_outbox ADD COLUMN checkout_id UUID REFERENCES checkout_sessions(id);
