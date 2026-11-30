CREATE TABLE hotel_prebook_attempts (
    user_id BIGINT NOT NULL REFERENCES users(id),
    provider_id BIGINT NOT NULL REFERENCES travel_providers(id),
    reference_hash BYTEA NOT NULL,
    status VARCHAR(20) NOT NULL CHECK (status IN ('PENDING', 'UNKNOWN', 'UNAVAILABLE', 'COMPLETED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    session_id UUID UNIQUE REFERENCES hotel_prebook_sessions(id),
    PRIMARY KEY (user_id, provider_id, reference_hash),
    CHECK ((status = 'COMPLETED') = (session_id IS NOT NULL))
);

INSERT INTO hotel_prebook_attempts (user_id, provider_id, reference_hash, status, session_id)
SELECT DISTINCT ON (ho.user_id, ho.provider_id, sha256(convert_to(ho.provider_offer_reference, 'UTF8')))
       ho.user_id, ho.provider_id, sha256(convert_to(ho.provider_offer_reference, 'UTF8')),
       'COMPLETED', s.id
FROM hotel_prebook_sessions s
JOIN hotel_offers ho ON ho.id = s.hotel_offer_id
WHERE ho.user_id IS NOT NULL
ORDER BY ho.user_id, ho.provider_id, sha256(convert_to(ho.provider_offer_reference, 'UTF8')),
         s.created_at DESC, s.id DESC;
