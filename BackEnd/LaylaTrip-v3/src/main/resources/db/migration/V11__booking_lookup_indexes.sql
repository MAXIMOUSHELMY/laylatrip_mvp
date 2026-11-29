-- Match account booking history and reminder worker query patterns.
CREATE INDEX idx_supplier_orders_user_created ON supplier_test_orders(user_id, created_at DESC);
CREATE INDEX idx_supplier_orders_user_order ON supplier_test_orders(user_id, order_id);
CREATE INDEX idx_stay_orders_user_created ON stay_test_orders(user_id, created_at DESC);
CREATE INDEX idx_checkout_reminders_due ON checkout_reminders(due_at);
CREATE INDEX idx_travel_bookings_user_created ON travel_bookings(user_id, created_at DESC);
CREATE INDEX idx_demo_trip_bookings_user_created ON demo_trip_bookings(user_id, created_at DESC);
