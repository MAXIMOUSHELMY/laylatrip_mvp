ALTER TABLE bookings
    ADD COLUMN request_key VARCHAR(80),
    ADD COLUMN request_fingerprint BYTEA,
    ADD COLUMN offer_key TEXT,
    ADD COLUMN itinerary_snapshot JSONB,
    ADD COLUMN traveler_snapshot BYTEA,
    ADD COLUMN snapshot_key_id VARCHAR(64);

CREATE UNIQUE INDEX uq_booking_request ON bookings (user_id, request_key)
    WHERE request_key IS NOT NULL;
CREATE UNIQUE INDEX uq_booking_offer ON bookings (booking_type, md5(offer_key))
    WHERE offer_key IS NOT NULL;

ALTER TABLE bookings ADD CONSTRAINT chk_checkout_snapshot CHECK (
    request_key IS NULL OR (request_fingerprint IS NOT NULL AND offer_key IS NOT NULL
        AND itinerary_snapshot IS NOT NULL AND traveler_snapshot IS NOT NULL AND snapshot_key_id IS NOT NULL
        AND status IN ('SUBMITTING','UNKNOWN','REJECTED','CONFIRMED','CANCEL_PENDING','CANCEL_UNKNOWN','CANCELED'))
);

ALTER TABLE flight_bookings ADD COLUMN confirmation_reference VARCHAR(100);

CREATE TABLE booking_events (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    booking_id BIGINT NOT NULL REFERENCES bookings(id),
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_booking_events_booking ON booking_events (booking_id, id);

CREATE UNIQUE INDEX uq_sandbox_payment_booking ON payments (booking_id)
    WHERE gateway = 'SANDBOX_SIMULATED';

ALTER TABLE hotel_offers ADD COLUMN occupancy_snapshot JSONB;

CREATE TABLE booking_cancellation_quotes (
    booking_id BIGINT PRIMARY KEY REFERENCES bookings(id),
    quote_reference VARCHAR(200),
    refund_amount NUMERIC(12,2),
    currency CHAR(3),
    refund_to VARCHAR(64),
    expires_at TIMESTAMPTZ NOT NULL
);
