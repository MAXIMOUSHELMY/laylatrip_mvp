ALTER TABLE travel_providers
    ADD CONSTRAINT uq_travel_providers_api_identifier UNIQUE (api_identifier);
ALTER TABLE hotels ADD COLUMN provider_id BIGINT REFERENCES travel_providers(id);

-- Leave ambiguous historical identities intact.
WITH known_owner AS (
    SELECT hotel_id, MIN(provider_id) AS provider_id
    FROM hotel_offers
    GROUP BY hotel_id
    HAVING COUNT(DISTINCT provider_id) = 1
)
UPDATE hotels h SET provider_id = known_owner.provider_id
FROM known_owner WHERE known_owner.hotel_id = h.id;

CREATE UNIQUE INDEX ux_hotels_provider_city_reference
    ON hotels (provider_id, city_id, provider_hotel_reference);
DROP INDEX ux_hotels_city_reference;

CREATE INDEX idx_hotel_offers_owner_provider_latest
    ON hotel_offers (user_id, provider_id, md5(provider_offer_reference), fetched_at DESC, id DESC);
