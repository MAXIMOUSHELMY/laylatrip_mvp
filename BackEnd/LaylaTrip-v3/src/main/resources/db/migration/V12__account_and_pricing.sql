ALTER TABLE app_users ADD COLUMN session_version INTEGER NOT NULL DEFAULT 0;
CREATE TABLE password_reset_codes (
 user_id UUID PRIMARY KEY REFERENCES app_users(id), code_hash VARCHAR(100) NOT NULL,
 expires_at TIMESTAMP WITH TIME ZONE NOT NULL, attempts INTEGER NOT NULL CHECK (attempts BETWEEN 0 AND 3)
);
CREATE INDEX idx_password_reset_expiry ON password_reset_codes(expires_at);
CREATE TABLE commission_policy (
 id INTEGER PRIMARY KEY CHECK (id=1), flight_percent NUMERIC(5,2) NOT NULL CHECK (flight_percent BETWEEN 0 AND 100),
 stay_percent NUMERIC(5,2) NOT NULL CHECK (stay_percent BETWEEN 0 AND 100)
);
INSERT INTO commission_policy(id,flight_percent,stay_percent) VALUES (1,0,0);
