ALTER TABLE travelers
    ADD COLUMN passport_ciphertext BYTEA,
    ADD COLUMN passport_key_id VARCHAR(64),
    ADD CONSTRAINT chk_passport_envelope CHECK (
        (passport_ciphertext IS NULL) = (passport_key_id IS NULL)
        AND (passport_ciphertext IS NULL OR passport_number IS NULL)
    );

CREATE INDEX idx_travelers_passport_legacy ON travelers (id) WHERE passport_number IS NOT NULL;
CREATE INDEX idx_travelers_passport_key ON travelers (passport_key_id, id) WHERE passport_key_id IS NOT NULL;
