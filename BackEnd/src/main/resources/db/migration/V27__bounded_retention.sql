ALTER TABLE account_refresh_tokens
    DROP CONSTRAINT account_refresh_tokens_session_id_fkey,
    ADD CONSTRAINT account_refresh_tokens_session_id_fkey
        FOREIGN KEY (session_id) REFERENCES account_sessions(id) ON DELETE CASCADE;

ALTER TABLE flight_segments
    DROP CONSTRAINT flight_segments_flight_offer_id_fkey,
    ADD CONSTRAINT flight_segments_flight_offer_id_fkey
        FOREIGN KEY (flight_offer_id) REFERENCES flight_offers(id) ON DELETE CASCADE;

ALTER TABLE email_outbox
    DROP CONSTRAINT email_outbox_otp_id_fkey,
    ADD CONSTRAINT email_outbox_otp_id_fkey
        FOREIGN KEY (otp_id) REFERENCES otp_challenges(id) ON DELETE SET NULL;

CREATE INDEX idx_account_sessions_expiry ON account_sessions(expires_at,id);
CREATE INDEX idx_account_refresh_session ON account_refresh_tokens(session_id);
CREATE INDEX idx_otp_expiry ON otp_challenges(expires_at,id);
CREATE INDEX idx_outbox_otp ON email_outbox(otp_id) WHERE otp_id IS NOT NULL;
CREATE INDEX idx_ai_confirmation_expiry ON ai_action_confirmations(expires_at,id);
CREATE INDEX idx_chat_retention ON chat_messages(created_at,id);
CREATE INDEX idx_hotel_prebook_offer ON hotel_prebook_sessions(hotel_offer_id);
CREATE INDEX idx_flight_booking_offer_lookup ON flight_bookings(flight_offer_id);
CREATE INDEX idx_hotel_booking_offer_lookup ON hotel_bookings(hotel_offer_id);
CREATE INDEX idx_checkout_flight_retention ON checkout_sessions(offer_reference)
    WHERE kind='FLIGHT' AND state='OPEN' AND length(offer_reference)<=255;
