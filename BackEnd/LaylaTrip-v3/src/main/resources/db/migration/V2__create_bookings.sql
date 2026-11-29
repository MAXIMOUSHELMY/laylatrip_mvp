CREATE TABLE travel_bookings (
  id UUID PRIMARY KEY,
  user_id UUID NOT NULL,
  idempotency_key VARCHAR(100) NOT NULL,
  offer_id VARCHAR(255) NOT NULL,
  offer_type VARCHAR(255) NOT NULL,
  title VARCHAR(255) NOT NULL,
  amount NUMERIC(38,2) NOT NULL,
  currency VARCHAR(255) NOT NULL,
  status VARCHAR(255) NOT NULL,
  created_at TIMESTAMP WITH TIME ZONE NOT NULL,
  CONSTRAINT uk_booking_idempotency UNIQUE (user_id,idempotency_key)
);
