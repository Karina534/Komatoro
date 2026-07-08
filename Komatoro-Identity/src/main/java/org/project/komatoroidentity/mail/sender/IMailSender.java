package org.project.komatoroidentity.mail.sender;

public interface IMailSender {
    void sendConfirmationEmail(String recipientAddress, String content, String subject);
}
