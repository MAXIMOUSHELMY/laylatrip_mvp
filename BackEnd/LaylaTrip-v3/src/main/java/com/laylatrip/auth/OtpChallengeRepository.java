package com.laylatrip.auth;

import java.time.OffsetDateTime;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OtpChallengeRepository extends JpaRepository<OtpChallenge, String> {

    @Modifying
    @Query("DELETE FROM OtpChallenge o WHERE o.expiresAt <= :now")
    int deleteExpired(@Param("now") OffsetDateTime now);
}
