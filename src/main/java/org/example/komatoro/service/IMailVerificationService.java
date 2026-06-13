package org.example.komatoro.service;

import org.example.komatoro.dto.response.user.UserDTOResponse;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public interface IMailVerificationService {
    void confirmRegistration(String email, String appUrl, Locale locale);
    void verifyEmailToken(String token);
}
