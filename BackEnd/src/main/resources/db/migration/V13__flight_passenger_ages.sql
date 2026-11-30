ALTER TABLE flight_offers
ADD COLUMN minor_ages VARCHAR(80);

UPDATE flight_offers
SET minor_ages = '[]'
WHERE adults_count IS NOT NULL;