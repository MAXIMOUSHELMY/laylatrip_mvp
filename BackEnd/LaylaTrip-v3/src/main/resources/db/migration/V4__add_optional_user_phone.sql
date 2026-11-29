-- Optional contact details for the accessible investor-demo registration form.
ALTER TABLE app_users ADD COLUMN phone_country_code VARCHAR(5);
ALTER TABLE app_users ADD COLUMN phone_number VARCHAR(15);
