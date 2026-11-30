CREATE TABLE payment_operations (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    payment_id BIGINT NOT NULL REFERENCES payments(id),
    request_key VARCHAR(100) NOT NULL,
    operation VARCHAR(30) NOT NULL,
    amount NUMERIC(12,2),
    outcome VARCHAR(30) NOT NULL,
    transaction_reference VARCHAR(100) NOT NULL UNIQUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(payment_id, request_key)
);

CREATE TABLE payment_webhook_receipts (
    event_id VARCHAR(80) PRIMARY KEY,
    payload_digest BYTEA NOT NULL,
    received_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE booking_financial_snapshots (
    booking_id BIGINT PRIMARY KEY REFERENCES bookings(id),
    currency CHAR(3) NOT NULL,
    supplier_quote NUMERIC(12,2) NOT NULL CHECK (supplier_quote >= 0),
    markup NUMERIC(12,2) NOT NULL,
    service_fee NUMERIC(12,2) NOT NULL,
    discount NUMERIC(12,2) NOT NULL,
    tax NUMERIC(12,2) NOT NULL,
    additional_charge NUMERIC(12,2) NOT NULL,
    provider_commission NUMERIC(12,2),
    processing_fee NUMERIC(12,2),
    selling_price NUMERIC(12,2) NOT NULL CHECK (selling_price > 0),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE FUNCTION reject_financial_history_mutation() RETURNS trigger
LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION 'Financial history is append-only';
END;
$$;

CREATE TRIGGER immutable_booking_financial_snapshot
BEFORE UPDATE OR DELETE ON booking_financial_snapshots
FOR EACH ROW EXECUTE FUNCTION reject_financial_history_mutation();

CREATE TRIGGER immutable_payment_operation
BEFORE UPDATE OR DELETE ON payment_operations
FOR EACH ROW EXECUTE FUNCTION reject_financial_history_mutation();

CREATE UNIQUE INDEX uq_sandbox_refund_transaction ON refunds(payment_id, gateway_refund_reference)
    WHERE gateway_refund_reference IS NOT NULL AND status = 'SIMULATED_REFUNDED';
