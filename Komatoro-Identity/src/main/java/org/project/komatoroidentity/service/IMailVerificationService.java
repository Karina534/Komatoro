package org.project.komatoroidentity.service;

import org.project.komatoroidentity.model.EmailTokenPurpose;
import org.project.komatoroidentity.model.EmailVerificationToken;
import org.project.komatoroidentity.model.User;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Locale;

public interface IMailVerificationService {
    void confirmEmail(String token);
    void resendEmailToken(UserDetails userDetails, String email, Locale locale);
    EmailVerificationToken generateVerificationToken(User user, EmailTokenPurpose purpose);
    String generateAndSaveVerificationToken(User user, EmailTokenPurpose purpose);
    String requestEmailChange(User user);
}
