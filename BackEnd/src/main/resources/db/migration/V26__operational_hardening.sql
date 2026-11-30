CREATE TABLE http_rate_windows (
    scope_digest BYTEA NOT NULL,
    minute BIGINT NOT NULL,
    hits INTEGER NOT NULL CHECK(hits > 0),
    PRIMARY KEY(scope_digest, minute)
);
CREATE INDEX idx_http_rate_expiry ON http_rate_windows(minute);

ALTER TABLE users ADD COLUMN accessibility_preferences JSONB NOT NULL DEFAULT '{}'::jsonb;

CREATE TABLE privileged_identities (
    user_id BIGINT PRIMARY KEY REFERENCES staff_members(user_id),
    external_subject VARCHAR(255) NOT NULL UNIQUE
);
CREATE TABLE privileged_step_up_receipts (
    digest BYTEA PRIMARY KEY,
    expires_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_step_up_expiry ON privileged_step_up_receipts(expires_at);
CREATE INDEX idx_prebook_reconciliation ON hotel_prebook_attempts(created_at)
    WHERE status IN ('PENDING','UNKNOWN');
CREATE INDEX idx_bookings_user_page ON bookings(user_id,id DESC);
