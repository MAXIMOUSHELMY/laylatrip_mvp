CREATE TABLE demo_trip_bookings (
  id UUID PRIMARY KEY,
  user_id UUID NOT NULL,
  idempotency_key VARCHAR(100) NOT NULL,
  flight_offer_id VARCHAR(255) NOT NULL,
  hotel_offer_id VARCHAR(255) NOT NULL,
  nights INTEGER NOT NULL,
  travelers INTEGER NOT NULL,
  flight_total NUMERIC(18,2) NOT NULL,
  hotel_total NUMERIC(18,2) NOT NULL,
  total_amount NUMERIC(18,2) NOT NULL,
  currency VARCHAR(3) NOT NULL,
  status VARCHAR(30) NOT NULL,
  created_at TIMESTAMP WITH TIME ZONE NOT NULL,
  version BIGINT NOT NULL,
  CONSTRAINT uk_demo_trip_user_key UNIQUE (user_id, idempotency_key)
);
