-- OTP codes now live 10 minutes (OtpService.EXPIRY_SECONDS=600) so email
-- delivery has time to arrive. V23 pinned expires_at to created_at+60s,
-- which made every registration OTP insert fail its CHECK constraint.
DO $$
DECLARE c record;
BEGIN
    FOR c IN
        SELECT conname FROM pg_constraint
        WHERE conrelid = 'otp_challenges'::regclass AND contype = 'c'
          AND pg_get_constraintdef(oid) LIKE '%expires_at%'
    LOOP
        EXECUTE format('ALTER TABLE otp_challenges DROP CONSTRAINT %I', c.conname);
    END LOOP;
END $$;
ALTER TABLE otp_challenges ADD CONSTRAINT ck_otp_expiry
    CHECK (expires_at > created_at
       AND expires_at <= created_at + INTERVAL '600 seconds');
