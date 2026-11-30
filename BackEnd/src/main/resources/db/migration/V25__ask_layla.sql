ALTER TABLE hotel_prebook_sessions ADD COLUMN supplier_terms JSONB;

ALTER TABLE ai_conversations ADD COLUMN turn_lease UUID, ADD COLUMN lease_until TIMESTAMPTZ;

ALTER TABLE users ADD COLUMN ai_language VARCHAR(24) NOT NULL DEFAULT 'auto',
    ADD COLUMN ai_accessible_text BOOLEAN NOT NULL DEFAULT TRUE;

CREATE TABLE ai_usage_daily (
    scope_id BIGINT NOT NULL CHECK(scope_id>=0),
    usage_day DATE NOT NULL,
    calls INTEGER NOT NULL DEFAULT 0,
    reserved_usd NUMERIC(20,10) NOT NULL DEFAULT 0,
    input_tokens BIGINT NOT NULL DEFAULT 0,
    output_tokens BIGINT NOT NULL DEFAULT 0,
    PRIMARY KEY(scope_id,usage_day)
);

CREATE TABLE ai_tool_audit (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    conversation_id BIGINT NOT NULL REFERENCES ai_conversations(id),
    tool VARCHAR(40) NOT NULL,
    outcome VARCHAR(24) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE ai_action_confirmations (
    id UUID PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id),
    conversation_id BIGINT NOT NULL REFERENCES ai_conversations(id),
    token_digest BYTEA NOT NULL UNIQUE,
    binding BYTEA NOT NULL,
    operation VARCHAR(20) NOT NULL CHECK(operation IN ('BOOK_FLIGHT','BOOK_HOTEL','CANCEL')),
    expires_at TIMESTAMPTZ NOT NULL,
    used_at TIMESTAMPTZ
);
