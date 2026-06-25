package org.example.komatoro.service;

import org.example.komatoro.exeption.NotFoundException;
import org.example.komatoro.exeption.TokenExpiredException;
import org.example.komatoro.exeption.TokenUsedException;
import org.example.komatoro.exeption.UserAlreadyVerified;
import org.example.komatoro.mail.event.OnResendEmailTokenEvent;
import org.example.komatoro.model.EmailTokenPurpose;
import org.example.komatoro.model.EmailTokenStatus;
import org.example.komatoro.model.EmailVerificationToken;
import org.example.komatoro.model.Role;
import org.example.komatoro.model.User;
import org.example.komatoro.repository.IEmailVerificationTokenRepository;
import org.example.komatoro.repository.IUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MailVerificationServiceTest {
    @Mock private IEmailVerificationTokenRepository verificationTokenRepository;
    @Mock private IUserRepository userRepository;
    @Mock private ApplicationEventPublisher eventPublisher;
    @InjectMocks private MailVerificationService mailVerificationService;

    private static final Long USER_ID = 1L;
    private final String appUrl = "http://localhost:8080";

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(mailVerificationService, "appUrl", appUrl);
    }

    @Test
    @DisplayName("Должен успешно подтвердить основную почту")
    void confirmEmail_MainToken_Success() {
        String token = UUID.randomUUID().toString();
        User user = new User("Name", "name@mail.ru", "password", Role.USER);
        EmailVerificationToken verificationToken = new EmailVerificationToken(
                token,
                Instant.now().plusSeconds(60 * 5),
                user,
                EmailTokenPurpose.MAIN
        );

        when(verificationTokenRepository.findByToken(token))
                .thenReturn(Optional.of(verificationToken));

        mailVerificationService.confirmEmail(token);

        assertThat(user.isVerified()).isTrue();
        assertThat(verificationToken.getStatus()).isEqualTo(EmailTokenStatus.VERIFIED);
        verify(userRepository).save(user);
        verify(verificationTokenRepository).save(verificationToken);
    }

    @Test
    @DisplayName("Должен успешно подтвердить смену почты")
    void confirmEmail_ChangeToken_Success() {
        String token = UUID.randomUUID().toString();
        User user = new User("Name", "name@mail.ru", "password", Role.USER);
        user.setOverrideEmail("new@mail.ru");
        EmailVerificationToken verificationToken = new EmailVerificationToken(
                token,
                Instant.now().plusSeconds(60 * 5),
                user,
                EmailTokenPurpose.CHANGE
        );

        when(verificationTokenRepository.findByToken(token))
                .thenReturn(Optional.of(verificationToken));

        mailVerificationService.confirmEmail(token);

        assertThat(user.getEmail()).isEqualTo("new@mail.ru");
        assertThat(user.getOverrideEmail()).isNull();
        assertThat(user.isVerified()).isTrue();
        assertThat(verificationToken.getStatus()).isEqualTo(EmailTokenStatus.VERIFIED);
        verify(userRepository).save(user);
        verify(verificationTokenRepository).save(verificationToken);
    }

    @Test
    @DisplayName("Должен бросить TokenExpiredException для просроченного токена")
    void confirmEmail_TokenIsExpired_ThrowException() {
        String token = UUID.randomUUID().toString();
        User user = new User("Name", "name@mail.ru", "password", Role.USER);
        EmailVerificationToken verificationToken = new EmailVerificationToken(
                token,
                Instant.now().minusSeconds(60 * 5),
                user,
                EmailTokenPurpose.MAIN
        );

        when(verificationTokenRepository.findByToken(token))
                .thenReturn(Optional.of(verificationToken));

        assertThatThrownBy(() -> mailVerificationService.confirmEmail(token))
                .isInstanceOf(TokenExpiredException.class);

        assertThat(verificationToken.getStatus()).isEqualTo(EmailTokenStatus.EXPIRED);
        assertThat(user.isVerified()).isFalse();
        verify(userRepository, never()).save(any(User.class));
        verify(verificationTokenRepository).save(verificationToken);
    }

    @Test
    @DisplayName("Должен бросить TokenUsedException для уже использованного токена")
    void confirmEmail_AlreadyVerifiedToken_ThrowException() {
        String token = UUID.randomUUID().toString();
        User user = new User("Name", "name@mail.ru", "password", Role.USER);
        EmailVerificationToken verificationToken = new EmailVerificationToken(
                token,
                Instant.now().plusSeconds(60 * 5),
                user,
                EmailTokenPurpose.MAIN
        );
        verificationToken.setStatus(EmailTokenStatus.VERIFIED);

        when(verificationTokenRepository.findByToken(token))
                .thenReturn(Optional.of(verificationToken));

        assertThatThrownBy(() -> mailVerificationService.confirmEmail(token))
                .isInstanceOf(TokenUsedException.class);

        verify(userRepository, never()).save(any(User.class));
        verify(verificationTokenRepository, never()).save(any(EmailVerificationToken.class));
    }

    @Test
    @DisplayName("Должен бросить NotFoundException, если токен не найден")
    void confirmEmail_TokenNotFound_ThrowException() {
        String token = UUID.randomUUID().toString();

        when(verificationTokenRepository.findByToken(token))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> mailVerificationService.confirmEmail(token))
                .isInstanceOf(NotFoundException.class);

        verify(userRepository, never()).save(any(User.class));
        verify(verificationTokenRepository, never()).save(any(EmailVerificationToken.class));
    }

    @Test
    @DisplayName("Должен успешно отправить повторный токен на основную почту")
    void resendEmailToken_MainEmail_Success() {
        User user = user("Name", "name@mail.ru", "password");
        user.setVerified(false);
        UserDetails userDetails = userDetails(user);
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
        when(verificationTokenRepository.findByUserAndStatus(user, EmailTokenStatus.PENDING))
                .thenReturn(Optional.empty());

        mailVerificationService.resendEmailToken(userDetails, user.getEmail(), Locale.ENGLISH);

        ArgumentCaptor<OnResendEmailTokenEvent> captor = ArgumentCaptor.forClass(OnResendEmailTokenEvent.class);
        verify(eventPublisher).publishEvent(captor.capture());
        assertThat(captor.getValue().getEmail()).isEqualTo(user.getEmail());
        assertThat(captor.getValue().getToken()).isNotBlank();
        assertThat(captor.getValue().getAppUrl()).isEqualTo(appUrl);
        assertThat(captor.getValue().getLocale()).isEqualTo(Locale.ENGLISH);
        assertThat(captor.getValue().getSubject()).isEqualTo("Email verification");
        ArgumentCaptor<EmailVerificationToken> tokenCaptor = ArgumentCaptor.forClass(EmailVerificationToken.class);
        verify(verificationTokenRepository).save(tokenCaptor.capture());
        assertThat(tokenCaptor.getValue().getUser()).isSameAs(user);
        assertThat(tokenCaptor.getValue().getPurpose()).isEqualTo(EmailTokenPurpose.MAIN);
    }

    @Test
    @DisplayName("Должен успешно отправить токен на override email")
    void resendEmailToken_OverrideEmail_Success() {
        User user = user("Name", "name@mail.ru", "password");
        user.setOverrideEmail("new@mail.ru");
        user.setVerified(false);
        UserDetails userDetails = userDetails(user);
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
        when(verificationTokenRepository.findByUserAndStatus(user, EmailTokenStatus.PENDING))
                .thenReturn(Optional.empty());

        mailVerificationService.resendEmailToken(userDetails, "new@mail.ru", Locale.ENGLISH);

        ArgumentCaptor<OnResendEmailTokenEvent> captor = ArgumentCaptor.forClass(OnResendEmailTokenEvent.class);
        verify(eventPublisher).publishEvent(captor.capture());
        assertThat(captor.getValue().getEmail()).isEqualTo("new@mail.ru");
        assertThat(captor.getValue().getAppUrl()).isEqualTo(appUrl);
        ArgumentCaptor<EmailVerificationToken> tokenCaptor = ArgumentCaptor.forClass(EmailVerificationToken.class);
        verify(verificationTokenRepository).save(tokenCaptor.capture());
        assertThat(tokenCaptor.getValue().getUser()).isSameAs(user);
        assertThat(tokenCaptor.getValue().getPurpose()).isEqualTo(EmailTokenPurpose.CHANGE);
    }

    @Test
    @DisplayName("Должен запретить повторную отправку на уже подтвержденную основную почту")
    void resendEmailToken_MainEmailAlreadyVerified_ThrowException() {
        User user = user("Name", "name@mail.ru", "password");
        user.setVerified(true);
        UserDetails userDetails = userDetails(user);
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> mailVerificationService.resendEmailToken(userDetails, user.getEmail(), Locale.ENGLISH))
                .isInstanceOf(UserAlreadyVerified.class);

        verify(verificationTokenRepository, never()).save(any(EmailVerificationToken.class));
        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    @DisplayName("Должен бросить RuntimeException для чужого email")
    void resendEmailToken_InvalidEmail_ThrowException() {
        User user = user("Name", "name@mail.ru", "password");
        user.setOverrideEmail("new@mail.ru");
        UserDetails userDetails = userDetails(user);
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> mailVerificationService.resendEmailToken(userDetails, "other@mail.ru", Locale.ENGLISH))
                .isInstanceOf(RuntimeException.class);

        verify(verificationTokenRepository, never()).save(any(EmailVerificationToken.class));
        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    @DisplayName("Должен заменить pending токен при запросе смены email")
    void requestEmailChange_DeleteOldTokenAndCreateNewOne() {
        User user = new User("Name", "name@mail.ru", "password", Role.USER);
        EmailVerificationToken oldToken = new EmailVerificationToken(
                "old-token",
                Instant.now().plusSeconds(60 * 5),
                user,
                EmailTokenPurpose.CHANGE
        );

        when(verificationTokenRepository.findByUserAndStatus(user, EmailTokenStatus.PENDING))
                .thenReturn(Optional.of(oldToken));

        String token = mailVerificationService.requestEmailChange(user);

        assertThat(token).isNotBlank();
        verify(verificationTokenRepository).delete(oldToken);
        verify(verificationTokenRepository).save(any(EmailVerificationToken.class));
    }

    @Test
    @DisplayName("Должен бросить NotFoundException, если пользователь не найден")
    void resendEmailToken_UserNotFound_ThrowException() {
        UserDetails userDetails = mock(UserDetails.class);
        when(userDetails.getUsername()).thenReturn("404");
        when(userRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> mailVerificationService.resendEmailToken(userDetails, "missing@mail.ru", Locale.ENGLISH))
                .isInstanceOf(NotFoundException.class);

        verify(verificationTokenRepository, never()).save(any(EmailVerificationToken.class));
        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    @DisplayName("Должен удалить старый pending токен перед повторной отправкой email verification")
    void resendEmailToken_DeleteOldPendingTokenBeforeCreatingNewOne() {
        User user = user("Name", "name@mail.ru", "password");
        user.setVerified(false);
        UserDetails userDetails = userDetails(user);
        EmailVerificationToken oldToken = new EmailVerificationToken(
                "old-token",
                Instant.now().plusSeconds(60 * 5),
                user,
                EmailTokenPurpose.MAIN
        );

        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
        when(verificationTokenRepository.findByUserAndStatus(user, EmailTokenStatus.PENDING))
                .thenReturn(Optional.of(oldToken));

        mailVerificationService.resendEmailToken(userDetails, user.getEmail(), Locale.ENGLISH);

        verify(verificationTokenRepository).delete(oldToken);
        verify(verificationTokenRepository).save(any(EmailVerificationToken.class));
        verify(eventPublisher).publishEvent(any(OnResendEmailTokenEvent.class));
    }

    private User user(String username, String email, String password) {
        User user = new User(username, email, password, Role.USER);
        user.setId(USER_ID);
        return user;
    }

    private UserDetails userDetails(User user) {
        UserDetails userDetails = mock(UserDetails.class);
        when(userDetails.getUsername()).thenReturn(String.valueOf(user.getId()));
        return userDetails;
    }
}
