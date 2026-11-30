CREATE UNIQUE INDEX IF NOT EXISTS ux_hotels_city_reference
ON hotels (city_id, provider_hotel_reference);

CREATE INDEX IF NOT EXISTS idx_hotel_offers_provider_reference
ON hotel_offers (provider_id);

CREATE INDEX IF NOT EXISTS idx_hotel_offers_expires_at
ON hotel_offers (expires_at);