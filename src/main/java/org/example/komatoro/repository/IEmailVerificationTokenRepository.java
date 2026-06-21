package org.example.komatoro.repository;

import org.example.komatoro.model.EmailTokenStatus;
import org.example.komatoro.model.EmailVerificationToken;
import org.example.komatoro.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface IEmailVerificationTokenRepository extends JpaRepository<EmailVerificationToken, Long> {
    Optional<EmailVerificationToken> findByToken(String token);
    Optional<EmailVerificationToken> findByUser(User user);
    Optional<EmailVerificationToken> findByUserAndStatus(User user, EmailTokenStatus status);
}
