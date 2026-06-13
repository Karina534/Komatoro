package org.example.komatoro.mail.sender;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class MailConfirmationSender implements IMailSender {
    @Value("${spring.mail.from}")
    private String fromEmail;
    private final JavaMailSender javaMailSender;

    public MailConfirmationSender(JavaMailSender javaMailSender) {
        this.javaMailSender = javaMailSender;
    }

    @Async
    @Override
    public void sendConfirmationEmail(String recipientAddress, String content) {
        String subject = "Registration Confirmation";

        SimpleMailMessage email = new SimpleMailMessage();
        email.setFrom(fromEmail);
        email.setTo(recipientAddress);
        email.setSubject(subject);
        email.setText(content);
        javaMailSender.send(email);
    }
}
