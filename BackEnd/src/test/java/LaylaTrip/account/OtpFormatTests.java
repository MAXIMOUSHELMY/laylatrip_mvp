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
}
