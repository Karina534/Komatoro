package org.example.komatoro.service;

import org.example.komatoro.exeption.NotFoundException;
import org.example.komatoro.exeption.TokenExpiredException;
import org.example.komatoro.mail.sender.IMailSender;
import org.example.komatoro.model.EmailVerificationToken;
import org.example.komatoro.model.Role;
import org.example.komatoro.model.User;
import org.example.komatoro.repository.IEmailVerificationTokenRepository;
import org.example.komatoro.repository.IUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.MessageSource;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MailVerificationServiceTest {
    @Mock private MessageSource messageSource;
    @Mock private IEmailVerificationTokenRepository verificationTokenRepository;
    @Mock private IUserRepository userRepository;
    @Mock private IMailSender mailSender;

    @InjectMocks private MailVerificationService mailVerificationService;

    private final String appUrl = "http://localhost:8080";

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(mailVerificationService, "appUrl", appUrl);
    }

    @Test
    @DisplayName("Успешное создание токена и отправка письма")
    void confirmRegistration_SuccessSend() {
        when(messageSource.getMessage(
                eq("message.regSucc"),
                any(),
                anyString(),
                any(Locale.class)
        )).thenReturn("You registered successfully. To confirm your registration, please click the link below:");
        String token = UUID.randomUUID().toString();

        mailVerificationService.confirmRegistration("name@mail.ru", token, appUrl, Locale.ENGLISH);

        verify(mailSender).sendConfirmationEmail(
                eq("name@mail.ru"),
                anyString()
        );
    }

    @Test
    @DisplayName("Успешное подтверждение почты по токену из письма")
    void verifyEmailToken_SuccessVerification() {
        String token = UUID.randomUUID().toString();
        User user = new User("Name", "name@mail.ru", "password", Role.USER);

        when(verificationTokenRepository.findByToken(token))
                .thenReturn(Optional.of(new EmailVerificationToken(token, Instant.now().plusSeconds(60 * 5), user)));

        mailVerificationService.verifyEmailToken(token);

        assertThat(user.isVerified()).isTrue();
        verify(userRepository).save(user);
        verify(verificationTokenRepository).delete(any(EmailVerificationToken.class));
    }

    @Test
    @DisplayName("Токен из письма просрочен")
    void verifyEmailToken_TokenIsExpired() {
        String token = UUID.randomUUID().toString();
        User user = new User("Name", "name@mail.ru", "password", Role.USER);

        when(verificationTokenRepository.findByToken(token))
                .thenReturn(Optional.of(new EmailVerificationToken(token, Instant.now().minusSeconds(60 * 5), user)));

        assertThatThrownBy(() -> mailVerificationService.verifyEmailToken(token))
                .isInstanceOf(TokenExpiredException.class);

        assertThat(user.isVerified()).isFalse();
        verify(userRepository, never()).save(any(User.class));
        verify(verificationTokenRepository, never()).delete(any(EmailVerificationToken.class));
    }

    @Test
    @DisplayName("Успешная повторная отправка письма")
    void resendEmailToken_SuccessResend() {
        when(messageSource.getMessage(
                eq("message.regSucc"),
                any(),
                anyString(),
                any(Locale.class)
        )).thenReturn("You registered successfully. To confirm your registration, please click the link below:");

        User user = new User("Name", "name@mail.ru", "password", Role.USER);
        String oldToken = UUID.randomUUID().toString();
        EmailVerificationToken verificationToken =
                new EmailVerificationToken(oldToken, Instant.now().minusSeconds(60 * 5), user);
        UserDetails userDetails = mock(UserDetails.class);
        when(userDetails.getUsername()).thenReturn("name@mail.ru");

        when(userRepository.findByEmail("name@mail.ru")).thenReturn(Optional.of(user));
        when(verificationTokenRepository.findByUser(user)).thenReturn(Optional.of(verificationToken));

        mailVerificationService.resendEmailToken(userDetails, Locale.ENGLISH);

        assertThat(verificationToken.getToken()).isNotEqualTo(oldToken);
        assertThat(verificationToken.getExpiryAt()).isAfter(Instant.now());

        verify(userRepository).findByEmail("name@mail.ru");
        verify(verificationTokenRepository).findByUser(user);
        verify(verificationTokenRepository).save(verificationToken);
        verify(mailSender).sendConfirmationEmail(eq("name@mail.ru"), anyString());
    }

    @Test
    @DisplayName("Пользователь не найден")
    void resendEmailToken_UserNotExist() {
        UserDetails userDetails = mock(UserDetails.class);
        when(userDetails.getUsername()).thenReturn("name@mail.ru");

        when(userRepository.findByEmail("name@mail.ru")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> mailVerificationService.resendEmailToken(userDetails, Locale.ENGLISH))
                .isInstanceOf(NotFoundException.class);

        verify(userRepository).findByEmail("name@mail.ru");
        verify(verificationTokenRepository, never()).findByUser(any(User.class));
        verify(verificationTokenRepository, never()).save(any(EmailVerificationToken.class));
        verify(mailSender, never()).sendConfirmationEmail(anyString(), anyString());
    }

    @Test
    @DisplayName("Старый токен не найден")
    void resendEmailToken_OldTokenNotFound() {
        User user = new User("Name", "name@mail.ru", "password", Role.USER);
        UserDetails userDetails = mock(UserDetails.class);
        when(userDetails.getUsername()).thenReturn("name@mail.ru");

        when(userRepository.findByEmail("name@mail.ru")).thenReturn(Optional.of(user));
        when(verificationTokenRepository.findByUser(user)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> mailVerificationService.resendEmailToken(userDetails, Locale.ENGLISH))
                .isInstanceOf(NotFoundException.class);

        verify(userRepository).findByEmail("name@mail.ru");
        verify(verificationTokenRepository).findByUser(user);
        verify(verificationTokenRepository, never()).save(any(EmailVerificationToken.class));
        verify(mailSender, never()).sendConfirmationEmail(anyString(), anyString());
    }
}
