package com.dedsec.zeroknow.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.dedsec.zeroknow.model.PasswordResetToken;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {
    Optional<PasswordResetToken> findByToken(String token);
}
