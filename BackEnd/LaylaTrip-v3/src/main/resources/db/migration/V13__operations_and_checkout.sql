-- Additive migration: do not change historical V1-V12 checksums.
ALTER TABLE supplier_test_orders ADD COLUMN service_fee NUMERIC(22,6) NOT NULL DEFAULT 0;
ALTER TABLE stay_test_orders ADD COLUMN service_fee NUMERIC(22,6) NOT NULL DEFAULT 0;
ALTER TABLE supplier_test_orders ADD CONSTRAINT flight_fee_nonnegative CHECK (service_fee >= 0);
ALTER TABLE stay_test_orders ADD CONSTRAINT stay_fee_nonnegative CHECK (service_fee >= 0);
CREATE TABLE staff_roles (
 user_id UUID PRIMARY KEY REFERENCES app_users(id),
 role VARCHAR(20) NOT NULL CHECK (role IN ('SUPPORT','FINANCE'))
);
CREATE TABLE staff_audit (
 id UUID PRIMARY KEY, actor_id UUID NOT NULL REFERENCES app_users(id),
 target_id UUID REFERENCES app_users(id), action VARCHAR(80) NOT NULL,
 created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL
);
CREATE TABLE checkout_resume (
 id UUID PRIMARY KEY, user_id UUID NOT NULL UNIQUE REFERENCES app_users(id),
 offer_id VARCHAR(100) NOT NULL, route VARCHAR(12) NOT NULL, depart VARCHAR(10) NOT NULL,
 expires_at TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE INDEX idx_checkout_resume_expiry ON checkout_resume(expires_at);
