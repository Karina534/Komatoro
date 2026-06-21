package org.example.komatoro.service;

import org.example.komatoro.model.EmailTokenPurpose;
import org.example.komatoro.model.EmailVerificationToken;
import org.example.komatoro.model.User;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Locale;

public interface IMailVerificationService {
    void confirmEmail(String token);
    void resendEmailToken(UserDetails userDetails, String email, Locale locale);
    EmailVerificationToken generateVerificationToken(User user, EmailTokenPurpose purpose);
    String generateAndSaveVerificationToken(User user, EmailTokenPurpose purpose);
    String requestEmailChange(User user);
}
