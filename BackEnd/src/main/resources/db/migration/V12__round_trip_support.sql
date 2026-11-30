ALTER TABLE flight_offers
ADD COLUMN trip_type VARCHAR(20)
NOT NULL DEFAULT 'ONE_WAY';

ALTER TABLE flight_offers
ADD COLUMN return_date DATE;

ALTER TABLE flight_offers
ADD COLUMN adults_count INTEGER;

ALTER TABLE flight_offers
ADD CONSTRAINT chk_flight_trip_type
CHECK (trip_type IN ('ONE_WAY', 'ROUND_TRIP'));

ALTER TABLE flight_offers
ADD CONSTRAINT chk_flight_return_date
CHECK (
    (trip_type = 'ONE_WAY' AND return_date IS NULL)
    OR
    (trip_type = 'ROUND_TRIP'
        AND return_date IS NOT NULL
        AND return_date >= departure_at::date)
);

ALTER TABLE flight_offers
ADD CONSTRAINT chk_flight_adults_count
CHECK (adults_count BETWEEN 1 AND 9);

ALTER TABLE flight_segments
ADD COLUMN slice_order INTEGER NOT NULL DEFAULT 1;

ALTER TABLE flight_segments
ADD CONSTRAINT chk_flight_slice_order
CHECK (slice_order IN (1, 2));