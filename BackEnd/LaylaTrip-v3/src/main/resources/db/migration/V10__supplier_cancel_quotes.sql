CREATE TABLE supplier_cancel_quotes (order_id VARCHAR(100) PRIMARY KEY, user_id UUID NOT NULL REFERENCES app_users(id), quote_id VARCHAR(100) NOT NULL);
