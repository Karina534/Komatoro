package org.project.komatoroidentity.repository;

import org.project.komatoroidentity.model.EmailTokenStatus;
import org.project.komatoroidentity.model.EmailVerificationToken;
import org.project.komatoroidentity.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface IEmailVerificationTokenRepository extends JpaRepository<EmailVerificationToken, Long> {
    Optional<EmailVerificationToken> findByToken(String token);
    Optional<EmailVerificationToken> findByUser(User user);
    Optional<EmailVerificationToken> findByUserAndStatus(User user, EmailTokenStatus status);
}
