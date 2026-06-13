package org.example.komatoro.service;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import org.example.komatoro.exeption.NotFoundException;
import org.example.komatoro.mail.DefaultEmailVerificationTokenFactory;
import org.example.komatoro.mail.EmailVerificationTokenSerializer;
import org.example.komatoro.mail.sender.IMailSender;
import org.example.komatoro.model.EmailVerificationToken;
import org.example.komatoro.model.User;
import org.example.komatoro.repository.IEmailVerificationTokenRepository;
import org.example.komatoro.repository.IUserRepository;
import org.example.komatoro.security.jwt.JwtToken;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.function.Function;

@Transactional
@RequiredArgsConstructor
@Service
public class MailVerificationService implements IMailVerificationService{
    private final MessageSource messageSource;
    private final EmailVerificationTokenSerializer emailVerificationTokenSerializer;
    private final IEmailVerificationTokenRepository emailVerificationTokenRepository;
    private final IUserRepository userRepository;

    @Qualifier("mailConfirmationSender")
    private final IMailSender mailSender;

    @Getter
    @Setter
    private Function<String, JwtToken> emailVerificationTokenFactory = new DefaultEmailVerificationTokenFactory();

    @Override
    public void confirmRegistration(String email, String appUrl, Locale locale) {
        String token = this.generateAndSaveEmailVerificationToken(email);

        String emailContent = this.buildEmailContent(appUrl, locale, token);
        mailSender.sendConfirmationEmail(email, emailContent);
    }

    @Override
    public void verifyEmailToken(String token) {
//        EmailVerificationToken verificationToken = emailVerificationTokenRepository.findByToken(token)
//                .orElseThrow(() -> new IllegalArgumentException("Invalid token"));
//
//        if (verificationToken.getExpiryAt().isBefore(java.time.LocalDateTime.now())) {
//            throw new IllegalArgumentException("Token expired");
//        }
//
//        User user = verificationToken.getUser();
//        user.setEnabled(true);
//        userRepository.save(user);
//        emailVerificationTokenRepository.delete(verificationToken);
    }

    private String generateAndSaveEmailVerificationToken(String email) {
        JwtToken token = emailVerificationTokenFactory.apply(email);
        String tokenString = emailVerificationTokenSerializer.apply(token);
        User user = userRepository.findByEmail(email).orElseThrow(() -> new NotFoundException(email, User.class));

        EmailVerificationToken verificationToken = new EmailVerificationToken(
                tokenString,
                token.expiresAt(),
                user
        );

        emailVerificationTokenRepository.save(verificationToken);

        return tokenString;
    }

    private String buildEmailContent(String appUrl, Locale locale, String token) {
        String confirmationUrl = appUrl + "/registrationConfirm?token=" + token;
        String message = messageSource
                .getMessage("message.regSucc",
                        null,
                        "You registered successfully. To confirm your registration, please click " +
                                "the link below:",
                        locale);
        return message + "\r\n" + confirmationUrl;
    }
}
