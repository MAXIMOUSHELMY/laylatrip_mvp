CREATE TABLE supplier_test_orders (
 offer_id VARCHAR(100) PRIMARY KEY,
 user_id UUID NOT NULL REFERENCES app_users(id),
 order_id VARCHAR(100),
 booking_reference VARCHAR(100),
 route VARCHAR(500) NOT NULL,
 amount VARCHAR(40) NOT NULL,
 currency VARCHAR(3) NOT NULL,
 status VARCHAR(40) NOT NULL,
 created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL
);
