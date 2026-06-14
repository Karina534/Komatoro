package org.example.komatoro.service;

import org.example.komatoro.dto.response.user.UserDTOResponse;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import java.util.Locale;

public interface IMailVerificationService {
    void confirmRegistration(String email, String token, String appUrl, Locale locale);
    void verifyEmailToken(String token);
    void resendEmailToken(UserDetails userDetails, Locale locale);
}
