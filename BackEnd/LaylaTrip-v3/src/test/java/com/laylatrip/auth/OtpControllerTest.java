package com.laylatrip.auth;

import com.laylatrip.notification.MailSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@SpringBootTest(properties = {
        "LAYLA_OTP_ENABLED=true",
        "app.otp.required=true"
})
class OtpControllerTest {

    @Autowired
    private OtpController otpController;

    @Autowired
    private OtpChallengeRepository challenges;

    @Autowired
    private PasswordEncoder encoder;

    @MockBean
    private MailSupport mail;

    @BeforeEach
    void setup() {
        challenges.deleteAll();
        when(mail.ready()).thenReturn(true);
    }

    @Test
    void sendAndVerifySuccess() {
        String email = "otp-success@example.com";
        Map<String, Boolean> res = otpController.send(Map.of("email", email));
        assertTrue(res.get("sent"));

        ArgumentCaptor<String> bodyCaptor = ArgumentCaptor.forClass(String.class);
        verify(mail).send(eq(email), anyString(), bodyCaptor.capture());

        String code = bodyCaptor.getValue().replaceAll(".*Your code: ([0-9]{7})\\..*", "$1");
        assertTrue(code.matches("[0-9]{7}"));
        assertTrue(challenges.findById(email).isPresent());

        assertDoesNotThrow(() -> otpController.verify(email, code));
        assertTrue(challenges.findById(email).isEmpty());
    }

    @Test
    void wrongCodeIncrementsAttemptsAndBlocksAfterThree() {
        String email = "otp-attempts@example.com";
        OffsetDateTime now = OffsetDateTime.now();
        challenges.saveAndFlush(new OtpChallenge(email, encoder.encode("1234567"), now, now.plusSeconds(60)));

        for (int i = 0; i < 3; i++) {
            ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                    () -> otpController.verify(email, "0000000"));
            assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        }

        // 4th attempt even with right code must fail with "Request a new verification code"
        ResponseStatusException locked = assertThrows(ResponseStatusException.class,
                () -> otpController.verify(email, "1234567"));
        assertEquals(HttpStatus.BAD_REQUEST, locked.getStatusCode());
        assertTrue(locked.getReason().contains("Request a new verification code"));
    }

    @Test
    void expiredCodeIsRejected() {
        String email = "otp-expired@example.com";
        OffsetDateTime past = OffsetDateTime.now().minusSeconds(120);
        challenges.saveAndFlush(new OtpChallenge(email, encoder.encode("7654321"), past, past.plusSeconds(60)));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> otpController.verify(email, "7654321"));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertTrue(ex.getReason().contains("Request a new verification code"));
    }

    @Test
    void resendDuringCooldownReturns429() {
        String email = "otp-cooldown@example.com";
        otpController.send(Map.of("email", email));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> otpController.send(Map.of("email", email)));
        assertEquals(HttpStatus.TOO_MANY_REQUESTS, ex.getStatusCode());
    }
}
