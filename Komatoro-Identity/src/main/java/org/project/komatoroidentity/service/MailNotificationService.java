package org.project.komatoroidentity.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.project.komatoroidentity.mail.sender.IMailSender;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Slf4j
@RequiredArgsConstructor
@Service
public class MailNotificationService implements IMailNotificationService{
    private final MessageSource messageSource;

    @Value("${app.email-confirm-url}")
    private String emailConfirmUrl;

    private final IMailSender mailSender;

    @Override
    public void sendConfirmEmail(String email, String token, String appUrl, Locale locale, String subject) {
        String emailContent = this.buildEmailContent(appUrl, locale, token);
        mailSender.sendConfirmationEmail(email, emailContent, subject);
        log.info("Sent confirmation email to {}", email);
    }

    private String buildEmailContent(String appUrl, Locale locale, String token) {
        String confirmationUrl = appUrl + emailConfirmUrl + "?token=" + token;
        String message = messageSource
                .getMessage("email.confirm.instructions",
                        null,
                        "To confirm your email, please click " +
                                "the link below:",
                        locale);
        return message + "\r\n" + confirmationUrl;
    }

}
