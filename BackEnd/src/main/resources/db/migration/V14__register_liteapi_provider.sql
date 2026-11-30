ALTER TABLE hotel_offers
ALTER COLUMN provider_offer_reference TYPE TEXT;

INSERT INTO travel_providers (
    name,
    provider_type,
    api_identifier,
    base_url,
    is_active,
    created_at
)
SELECT
    'LiteAPI',
    'HOTEL',
    'LITEAPI',
    'https://api.liteapi.travel',
    TRUE,
    CURRENT_TIMESTAMP
WHERE NOT EXISTS (
    SELECT 1 FROM travel_providers
    WHERE api_identifier = 'LITEAPI'
);