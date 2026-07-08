package org.project.komatoroidentity.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.project.komatoroidentity.exception.NotFoundException;
import org.project.komatoroidentity.exception.TokenExpiredException;
import org.project.komatoroidentity.exception.TokenUsedException;
import org.project.komatoroidentity.exception.UserAlreadyVerified;
import org.project.komatoroidentity.mail.event.OnResendEmailTokenEvent;
import org.project.komatoroidentity.mail.sender.IMailSender;
import org.project.komatoroidentity.model.EmailTokenPurpose;
import org.project.komatoroidentity.model.EmailTokenStatus;
import org.project.komatoroidentity.model.EmailVerificationToken;
import org.project.komatoroidentity.model.User;
import org.project.komatoroidentity.repository.IEmailVerificationTokenRepository;
import org.project.komatoroidentity.repository.IUserRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.MessageSource;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Transactional
@RequiredArgsConstructor
@Slf4j
@Service
public class MailVerificationService implements IMailVerificationService{
    private final IEmailVerificationTokenRepository emailVerificationTokenRepository;
    private final IUserRepository userRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Value("${app.base-url}")
    private String appUrl;

    @Override
    public void confirmEmail(String token) {
        EmailVerificationToken verificationToken = emailVerificationTokenRepository.findByToken(token)
                .orElseThrow(() -> new NotFoundException("Email verification token not found", EmailVerificationToken.class));

        if (verificationToken.getStatus().equals(EmailTokenStatus.EXPIRED)){
            throw new TokenExpiredException();
        }

        if (verificationToken.getStatus().equals(EmailTokenStatus.VERIFIED)){
            throw new TokenUsedException();
        }

        if (verificationToken.getExpiryAt().isBefore(Instant.now())) {
            verificationToken.setStatus(EmailTokenStatus.EXPIRED);
            emailVerificationTokenRepository.save(verificationToken);

            throw new TokenExpiredException();
        }

        if (verificationToken.getPurpose().equals(EmailTokenPurpose.MAIN)){
            verifyMainEmail(verificationToken);

        } else if (verificationToken.getPurpose().equals(EmailTokenPurpose.CHANGE)){
            verifyOverrideEmail(verificationToken);

        } else {
            throw new RuntimeException("Unsupported email verification token purpose");
        }
    }

    @Override
    public void resendEmailToken(UserDetails userDetails, String email, Locale locale) {
        Long userId = Long.valueOf(userDetails.getUsername());
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException(userId, User.class));

        checkEmail(user, email);
        deletePendingTokenIfExist(user);

        String token;
        if (email.equals(user.getEmail())){
            token = generateAndSaveVerificationToken(user, EmailTokenPurpose.MAIN);
        } else {
            token = generateAndSaveVerificationToken(user, EmailTokenPurpose.CHANGE);
        }

        eventPublisher.publishEvent(new OnResendEmailTokenEvent(email, token, appUrl, locale));
        log.info("Resent verification email to {}", email);
    }

    @Override
    public EmailVerificationToken generateVerificationToken(User user, EmailTokenPurpose purpose){
        String token = UUID.randomUUID().toString();
        EmailVerificationToken verificationToken = new EmailVerificationToken(
                token,
                Instant.now().plusSeconds(24 * 60 * 60), // токен действителен 24 часа
                user,
                purpose
        );
        return verificationToken;
    }

    @Override
    public String generateAndSaveVerificationToken(User user, EmailTokenPurpose purpose){
        EmailVerificationToken verificationToken = generateVerificationToken(user, purpose);
        emailVerificationTokenRepository.save(verificationToken);
        return verificationToken.getToken();
    }

    @Override
    public String requestEmailChange(User user){
        deletePendingTokenIfExist(user);
        return generateAndSaveVerificationToken(user,EmailTokenPurpose.CHANGE);
    }

    private void verifyMainEmail(EmailVerificationToken verificationToken){
        User user = verificationToken.getUser();
        user.setVerified(true);
        userRepository.save(user);
        setVerifiedVerificationToken(verificationToken);

        log.info("Confirmed email for user {}", user.getEmail());
    }

    private void verifyOverrideEmail(EmailVerificationToken verificationToken){
        User user = verificationToken.getUser();
        user.setEmail(user.getOverrideEmail());
        user.setOverrideEmail(null);
        user.setVerified(true);
        userRepository.save(user);
        setVerifiedVerificationToken(verificationToken);

        log.info("Confirmed email for user {}", user.getEmail());
    }

    private void setVerifiedVerificationToken(EmailVerificationToken verifiedVerificationToken){
        verifiedVerificationToken.setStatus(EmailTokenStatus.VERIFIED);
        emailVerificationTokenRepository.save(verifiedVerificationToken);
    }

    private void deletePendingTokenIfExist(User user){
        Optional<EmailVerificationToken> oldToken = emailVerificationTokenRepository.findByUserAndStatus(user, EmailTokenStatus.PENDING);
        oldToken.ifPresent(emailVerificationTokenRepository::delete);
    }

    private void checkEmail(User user, String email){
        if (!email.equals(user.getEmail()) && !email.equals(user.getOverrideEmail())) {
            log.error("User send not main and not override email for resending verification token.");
            throw new RuntimeException("Underfunded email for resend email verification token.");
        }

        if (email.equals(user.getEmail()) && user.isVerified()){
            throw new UserAlreadyVerified();
        }
    }
}
