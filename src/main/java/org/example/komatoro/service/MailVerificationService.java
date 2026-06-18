package org.example.komatoro.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.komatoro.exeption.NotFoundException;
import org.example.komatoro.exeption.TokenExpiredException;
import org.example.komatoro.mail.sender.IMailSender;
import org.example.komatoro.model.EmailVerificationToken;
import org.example.komatoro.model.User;
import org.example.komatoro.repository.IEmailVerificationTokenRepository;
import org.example.komatoro.repository.IUserRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.MessageSource;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

@Transactional
@RequiredArgsConstructor
@Slf4j
@Service
public class MailVerificationService implements IMailVerificationService{
    private final MessageSource messageSource;
    private final IEmailVerificationTokenRepository emailVerificationTokenRepository;
    private final IUserRepository userRepository;

    @Value("${app.base-url}")
    private String appUrl;

    @Value("${app.email-confirm-url}")
    private String emailConfirmUrl;

    @Qualifier("mailConfirmationSender")
    private final IMailSender mailSender;

    @Override
    public void confirmRegistration(String email, String token, String appUrl, Locale locale) {
        String emailContent = this.buildEmailContent(appUrl, locale, token);
        mailSender.sendConfirmationEmail(email, emailContent);
        log.info("Sent registration confirmation email to {}", email);
    }

    private String buildEmailContent(String appUrl, Locale locale, String token) {
        String confirmationUrl = appUrl + emailConfirmUrl + "?token=" + token;
        String message = messageSource
                .getMessage("message.regSucc",
                        null,
                        "You registered successfully. To confirm your registration, please click " +
                                "the link below:",
                        locale);
        return message + "\r\n" + confirmationUrl;
    }

    @Override
    public void verifyEmailToken(String token) {
        EmailVerificationToken jwtToken = emailVerificationTokenRepository.findByToken(token)
                .orElseThrow(() -> new NotFoundException(token, EmailVerificationToken.class));

        if (jwtToken.getExpiryAt().isBefore(Instant.now())) {
            throw new TokenExpiredException();
        }

        User user = jwtToken.getUser();
        user.setVerified(true);
        userRepository.save(user);

        emailVerificationTokenRepository.delete(jwtToken);
        log.info("Verified email for user {}", user.getEmail());
    }

    @Override
    public void resendEmailToken(UserDetails userDetails, Locale locale) {
        User user = userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new NotFoundException(userDetails.getUsername(), User.class));
        EmailVerificationToken oldToken = emailVerificationTokenRepository.findByUser(user)
                .orElseThrow(() -> new NotFoundException(userDetails.getUsername(), EmailVerificationToken.class));

        String token = UUID.randomUUID().toString();
        oldToken.setToken(token);
        oldToken.setExpiryAt(Instant.now().plusSeconds(24 * 60 * 60));
        emailVerificationTokenRepository.save(oldToken);

        String emailContent = this.buildEmailContent(appUrl, locale, token);
        mailSender.sendConfirmationEmail(userDetails.getUsername(), emailContent);
        log.info("Resent verification email to {}", userDetails.getUsername());
    }
}
