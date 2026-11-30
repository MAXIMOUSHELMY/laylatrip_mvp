ALTER TABLE users DROP CONSTRAINT ck_account_state;
ALTER TABLE users ADD CONSTRAINT ck_account_state CHECK (
    account_state IN ('LEGACY','PENDING','ACTIVE','SUSPENDED','DEACTIVATED')
    AND (account_state <> 'ACTIVE' OR email_verified_at IS NOT NULL)
);

CREATE TABLE staff_departments (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    active BOOLEAN NOT NULL DEFAULT TRUE
);
CREATE TABLE staff_members (
    user_id BIGINT PRIMARY KEY REFERENCES users(id),
    role VARCHAR(24) NOT NULL CHECK(role IN
        ('SUPER_ADMIN','ADMIN','BOOKING_MANAGER','FINANCE_MANAGER','CUSTOMER_SUPPORT','EMPLOYEE','AUDITOR')),
    active BOOLEAN NOT NULL DEFAULT FALSE,
    department_id BIGINT REFERENCES staff_departments(id)
);
CREATE TABLE staff_permissions (
    user_id BIGINT REFERENCES staff_members(user_id),
    permission VARCHAR(40) NOT NULL,
    PRIMARY KEY(user_id,permission)
);
CREATE TABLE staff_groups (id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, name VARCHAR(100) UNIQUE NOT NULL);
CREATE TABLE staff_group_permissions (
    group_id BIGINT REFERENCES staff_groups(id), permission VARCHAR(40) NOT NULL,
    PRIMARY KEY(group_id,permission)
);
CREATE TABLE staff_group_members (
    group_id BIGINT REFERENCES staff_groups(id), user_id BIGINT REFERENCES staff_members(user_id),
    PRIMARY KEY(group_id,user_id)
);
CREATE TABLE staff_invites (
    digest BYTEA PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES staff_members(user_id),
    expires_at TIMESTAMPTZ NOT NULL,
    used_at TIMESTAMPTZ
);
CREATE UNIQUE INDEX uq_staff_open_invite ON staff_invites(user_id) WHERE used_at IS NULL;

CREATE TABLE admin_audit (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    actor BIGINT NOT NULL REFERENCES users(id),
    action VARCHAR(50) NOT NULL,
    subject_type VARCHAR(24) NOT NULL,
    subject_id BIGINT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_admin_audit_time ON admin_audit(created_at,id);
CREATE TRIGGER immutable_admin_audit BEFORE UPDATE OR DELETE ON admin_audit
FOR EACH ROW EXECUTE FUNCTION reject_financial_history_mutation();

CREATE TABLE admin_notes (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    author BIGINT NOT NULL REFERENCES users(id),
    customer_id BIGINT REFERENCES users(id),
    booking_id BIGINT REFERENCES bookings(id),
    body VARCHAR(2000) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CHECK ((customer_id IS NULL) <> (booking_id IS NULL))
);
CREATE TABLE support_cases (
    booking_id BIGINT PRIMARY KEY REFERENCES bookings(id),
    assignee BIGINT NOT NULL REFERENCES staff_members(user_id)
);

CREATE TABLE admin_booking_requests (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    booking_id BIGINT NOT NULL REFERENCES bookings(id),
    kind VARCHAR(12) NOT NULL CHECK(kind IN ('REFUND','CANCEL')),
    requested_by BIGINT NOT NULL REFERENCES users(id),
    approved_by BIGINT REFERENCES users(id),
    amount NUMERIC(12,2),
    currency CHAR(3),
    cancellation_quote VARCHAR(200),
    hotel_charges_accepted BOOLEAN,
    state VARCHAR(16) NOT NULL DEFAULT 'REQUESTED',
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CHECK(approved_by IS NULL OR approved_by<>requested_by),
    CHECK((kind='REFUND' AND amount>0 AND currency IS NOT NULL) OR
          (kind='CANCEL' AND cancellation_quote IS NOT NULL)),
    CHECK(state IN ('REQUESTED','EXECUTING','COMPLETED','REJECTED','UNKNOWN'))
);
CREATE UNIQUE INDEX uq_pending_admin_booking_request ON admin_booking_requests(booking_id,kind)
    WHERE state IN ('REQUESTED','EXECUTING','UNKNOWN');

CREATE TABLE finance_rule_versions (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    kind VARCHAR(6) NOT NULL CHECK(kind IN ('FLIGHT','HOTEL')),
    currency CHAR(3) NOT NULL,
    requested_by BIGINT NOT NULL REFERENCES users(id),
    approved_by BIGINT REFERENCES users(id),
    fixed_markup NUMERIC(12,2) NOT NULL CHECK(fixed_markup>=0),
    percentage NUMERIC(10,6) NOT NULL CHECK(percentage>=0),
    fee NUMERIC(12,2) NOT NULL CHECK(fee>=0),
    discount NUMERIC(12,2) NOT NULL CHECK(discount>=0),
    state VARCHAR(12) NOT NULL DEFAULT 'PROPOSED' CHECK(state IN ('PROPOSED','ACTIVE','SUPERSEDED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CHECK(approved_by IS NULL OR approved_by<>requested_by)
);
CREATE UNIQUE INDEX uq_active_finance_rule ON finance_rule_versions(kind,currency) WHERE state='ACTIVE';

CREATE TABLE notification_business_jobs (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    booking_id BIGINT NOT NULL REFERENCES bookings(id),
    template VARCHAR(40) NOT NULL,
    dedupe_key VARCHAR(160) NOT NULL UNIQUE,
    due_at TIMESTAMPTZ NOT NULL,
    processed BOOLEAN NOT NULL DEFAULT FALSE
);
ALTER TABLE email_outbox ADD COLUMN business_booking_id BIGINT REFERENCES bookings(id);
CREATE INDEX idx_business_notifications_due ON notification_business_jobs(due_at) WHERE NOT processed;

CREATE INDEX idx_bookings_admin_date ON bookings(created_at,id);
CREATE INDEX idx_payments_admin_date ON payments(created_at,id);
CREATE INDEX idx_provider_attempts_admin_date ON provider_booking_attempts(requested_at,id);
