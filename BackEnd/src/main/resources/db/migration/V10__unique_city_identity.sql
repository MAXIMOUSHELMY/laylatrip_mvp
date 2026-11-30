CREATE UNIQUE INDEX IF NOT EXISTS uq_cities_name_country
ON cities (name, country_code);