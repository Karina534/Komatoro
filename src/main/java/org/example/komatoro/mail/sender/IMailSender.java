package org.example.komatoro.mail.sender;

import org.springframework.stereotype.Service;

@Service
public interface IMailSender {
    void sendConfirmationEmail(String recipientAddress, String content);
}
