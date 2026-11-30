CREATE UNIQUE INDEX IF NOT EXISTS uq_flight_provider_offer
ON flight_offers (provider_id, provider_offer_reference);