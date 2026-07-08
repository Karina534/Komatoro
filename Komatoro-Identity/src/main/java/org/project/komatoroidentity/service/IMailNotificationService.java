package org.project.komatoroidentity.service;

import java.util.Locale;

public interface IMailNotificationService {
    void sendConfirmEmail(String email, String token, String appUrl, Locale locale, String subject);
}
