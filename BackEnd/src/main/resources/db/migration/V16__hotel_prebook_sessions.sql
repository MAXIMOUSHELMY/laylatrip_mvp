ALTER TABLE hotel_offers
ADD COLUMN user_id BIGINT REFERENCES users(id);

CREATE INDEX idx_hotel_offers_user_expiry
ON hotel_offers (user_id, expires_at);

CREATE TABLE hotel_prebook_sessions (

    id UUID PRIMARY KEY,

    hotel_offer_id BIGINT NOT NULL
        REFERENCES hotel_offers(id),

    provider_prebook_reference TEXT NOT NULL,

    old_price NUMERIC(12,2) NOT NULL,

    current_price NUMERIC(12,2) NOT NULL,

    currency CHAR(3) NOT NULL,

    status VARCHAR(30) NOT NULL
        CHECK (status IN ('VERIFIED', 'PRICE_CHANGED')),

    created_at TIMESTAMP NOT NULL,

    expires_at TIMESTAMP NOT NULL,

    CHECK (old_price >= 0),

    CHECK (current_price >= 0),

    CHECK (expires_at > created_at)
);