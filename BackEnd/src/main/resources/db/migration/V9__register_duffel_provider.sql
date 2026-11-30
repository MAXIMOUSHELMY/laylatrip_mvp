INSERT INTO travel_providers (
    name,
    provider_type,
    api_identifier,
    base_url,
    is_active
)
SELECT
    'Duffel',
    'FLIGHT',
    'DUFFEL',
    'https://api.duffel.com',
    TRUE
WHERE NOT EXISTS (
    SELECT 1
    FROM travel_providers
    WHERE api_identifier = 'DUFFEL'
);