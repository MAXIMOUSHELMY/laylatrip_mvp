package LaylaTrip.account;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OtpFormatTests {
    @Test void sevenDigitsIncludingLeadingZeroes() {
        assertEquals("0000000", OtpService.formatCode(0));
        assertEquals("0123456", OtpService.formatCode(123456));
        assertEquals("9999999", OtpService.formatCode(9999999));
    }
    @Test void otpLivesLongEnoughForEmailDelivery() {
        org.junit.jupiter.api.Assertions.assertTrue(OtpService.EXPIRY_SECONDS >= 600);
    }
    // Regression: V23 pinned otp_challenges.expires_at to created_at+60s;
    // raising EXPIRY_SECONDS without V29 broke registration inserts.
    @Test void expiryMatchesDatabaseConstraint() throws Exception {
        var migration = java.nio.file.Path.of(
            "src/main/resources/db/migration/V29__otp_expiry_ten_minutes.sql");
        String sql = java.nio.file.Files.readString(migration);
        org.junit.jupiter.api.Assertions.assertTrue(
            sql.contains("INTERVAL '" + OtpService.EXPIRY_SECONDS + " seconds'"), sql);
    }
}
