package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.enums.TokenType;
import com.foxconn.smtchangeover.model.PasswordResetToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {

    Optional<PasswordResetToken> findByToken(String token);

    @Modifying
    @Query("UPDATE PasswordResetToken t SET t.used = true WHERE t.registrationNumber = :registrationNumber AND t.tokenType = :tokenType AND t.used = false")
    void invalidateAllByRegistrationNumberAndType(String registrationNumber, TokenType tokenType);

    Optional<PasswordResetToken> findTopByRegistrationNumberAndTokenTypeOrderByCreatedAtDesc(
            String registrationNumber, TokenType tokenType);
}
