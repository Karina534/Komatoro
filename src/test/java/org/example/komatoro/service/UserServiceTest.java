package org.example.komatoro.service;

import org.example.komatoro.dto.request.user.UserCreateDTORequest;
import org.example.komatoro.dto.request.user.ChangeEmail;
import org.example.komatoro.dto.request.userSettings.UserSettingsDTORequest;
import org.example.komatoro.dto.response.user.UserDTOResponse;
import org.example.komatoro.dto.response.user.UserWithSettingsDtoResponse;
import org.example.komatoro.exeption.AccountWithEmailAlreadyExist;
import org.example.komatoro.exeption.EmailAlreadyInUseException;
import org.example.komatoro.exeption.BusinessException;
import org.example.komatoro.exeption.NotFoundException;
import org.example.komatoro.exeption.UnsupportedFileType;
import org.example.komatoro.exeption.WrongCredentials;
import org.example.komatoro.mail.event.OnChangeEmailEvent;
import org.example.komatoro.mail.event.OnRegistrationCompleteEvent;
import org.example.komatoro.mapper.UserMapper;
import org.example.komatoro.model.*;
import org.example.komatoro.repository.IUserRepository;
import org.example.komatoro.security.CustomUserDetails;
import org.example.komatoro.security.jwt.TokenUser;
import org.example.komatoro.dto.response.user.PhotoDTO;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.Collections;
import java.util.Locale;
import java.util.Optional;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {
    @Mock private IUserRepository repository;
    @Mock private IUserSettingsService settingsService;
    @Mock private UserMapper userMapper;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private ApplicationEventPublisher publisher;
    @Mock private IMailVerificationService mailVerificationService;
    @Mock private IPhotoStorageService photoStorageService;
    @InjectMocks private UserService userService;

    private static User testUser;
    private static UserSettings testSettings;
    private static CustomUserDetails customUserDetails;
    private static TokenUser tokenUser;
    private final static Long USER_ID = 1L;
    private final static String USER_EMAIL = "testemail@mail.ru";
    private final static String USER_USERNAME = "testuser";
    private final static String PASSWORD = "password123";
    private final static String ENCODED_PASSWORD = "encodedPassword123";
    private final static String APP_URL = "http://localhost:8080";

    @BeforeAll
    static void setUp() {
        testUser = new User();
        testUser.setId(USER_ID);
        testUser.setEmail(USER_EMAIL);
        testUser.setUsername(USER_USERNAME);
        testUser.setPassword(PASSWORD);
        testUser.setRole(Role.USER);
        testUser.setVerified(true);

        testSettings = new UserSettings(testUser);
        testSettings.setPomodoroMinutes(25);
        testSettings.setLongBreakMinutes(15);
        testSettings.setShortBreakMinutes(5);
        testSettings.setLongBreakInterval(4);

        customUserDetails = new CustomUserDetails(testUser);
        tokenUser = new TokenUser(USER_EMAIL, USER_EMAIL,
                Collections.singleton(new SimpleGrantedAuthority("ROLE_USER")), null);
    }

    @BeforeEach
    void setAppUrl() {
        ReflectionTestUtils.setField(userService, "appUrl", APP_URL);
    }

    @Test
    @DisplayName("Должен успешно зарегистрировать нового пользователя")
    void registration_NewUser_ReturnUserDTOResponse() {
        // given
        UserCreateDTORequest request = new UserCreateDTORequest(
                USER_USERNAME, PASSWORD, USER_EMAIL, Role.USER
        );

        UserDTOResponse expectedResponse = new UserDTOResponse(
                USER_ID, USER_USERNAME, USER_EMAIL, Role.USER,
                testUser.getCreatedAt(), testUser.isVerified()
        );

        doReturn(Optional.empty()).when(repository).findByEmail(USER_EMAIL);
        doReturn(testUser).when(userMapper).dtoCreateToEntity(request);
        doReturn(ENCODED_PASSWORD).when(passwordEncoder).encode(PASSWORD);
        doReturn(testUser).when(repository).save(any(User.class));
        doReturn("token-123").when(mailVerificationService)
                .generateAndSaveVerificationToken(testUser, EmailTokenPurpose.MAIN);
        doNothing().when(publisher).publishEvent(any(OnRegistrationCompleteEvent.class));
        doReturn(expectedResponse).when(userMapper).toResponse(testUser);

        // when
        UserDTOResponse response = userService.registration(request, Locale.ENGLISH);

        // then
        assertNotNull(response);
        assertThat(response).isEqualTo(expectedResponse);

        verify(repository).findByEmail(USER_EMAIL);
        verify(userMapper).dtoCreateToEntity(request);
        verify(passwordEncoder).encode(PASSWORD);
        verify(mailVerificationService).generateAndSaveVerificationToken(testUser, EmailTokenPurpose.MAIN);
        verify(publisher).publishEvent(any(OnRegistrationCompleteEvent.class));
        verify(repository).save(argThat(user -> {
            assertThat(user.getDailyStats()).isNotNull();
            assertThat(user.getSettings()).isNotNull();
            return true;
        }));
        verify(userMapper).toResponse(testUser);
    }

    @Test
    @DisplayName("Должен выбросить AccountWithEmailAlreadyExist при регистрации существующего пользователя")
    void registration_UserAlreadyExist_ThrowRuntimeException() {
        UserCreateDTORequest request = new UserCreateDTORequest(
                USER_USERNAME, PASSWORD, USER_EMAIL, Role.USER
        );

        doReturn(Optional.of(testUser)).when(repository).findByEmail(USER_EMAIL);

        assertThatThrownBy(() -> userService.registration(request, Locale.ENGLISH))
                .isInstanceOf(AccountWithEmailAlreadyExist.class);

        verify(repository).findByEmail(USER_EMAIL);
        verify(userMapper, never()).dtoCreateToEntity(any());
        verify(passwordEncoder, never()).encode(any());
        verify(repository, never()).save(any(User.class));
        verify(publisher, never()).publishEvent(any(OnRegistrationCompleteEvent.class));
    }

    @Test
    @DisplayName("Должен успешно начать смену email")
    void changeEmail_ValidData_ReturnNewEmail() {
        ChangeEmail request = new ChangeEmail("new@mail.ru", PASSWORD);
        String token = "change-token-123";

        try {
            doReturn(Optional.of(testUser)).when(repository).findByEmail(USER_EMAIL);
            doReturn(false).when(repository).existsByEmail(request.newEmail());
            doReturn(false).when(repository).existsByOverrideEmail(request.newEmail());
            doReturn(true).when(passwordEncoder).matches(PASSWORD, testUser.getPassword());
            doReturn(testUser).when(repository).save(testUser);
            doReturn(token).when(mailVerificationService).requestEmailChange(testUser);

            String result = userService.changeEmail(customUserDetails, request, Locale.ENGLISH);

            assertThat(result).isEqualTo(request.newEmail());
            assertThat(testUser.getOverrideEmail()).isEqualTo(request.newEmail());

            verify(repository).findByEmail(USER_EMAIL);
            verify(repository).existsByEmail(request.newEmail());
            verify(repository).existsByOverrideEmail(request.newEmail());
            verify(passwordEncoder).matches(PASSWORD, testUser.getPassword());
            verify(repository).save(testUser);
            verify(mailVerificationService).requestEmailChange(testUser);

            verify(publisher).publishEvent(argThat(event ->
                    event instanceof OnChangeEmailEvent changeEvent
                            && request.newEmail().equals(changeEvent.getEmail())
                            && token.equals(changeEvent.getToken())
                            && APP_URL.equals(changeEvent.getAppUrl())
                            && Locale.ENGLISH.equals(changeEvent.getLocale())
            ));
        } finally {
            testUser.setOverrideEmail(null);
        }
    }

    @Test
    @DisplayName("Должен разрешить повторить тот же pending override email")
    void changeEmail_SamePendingOverrideEmail_ReturnNewEmail() {
        testUser.setOverrideEmail("new@mail.ru");
        ChangeEmail request = new ChangeEmail("new@mail.ru", PASSWORD);
        String token = "change-token-124";

        try {
            doReturn(Optional.of(testUser)).when(repository).findByEmail(USER_EMAIL);
            doReturn(false).when(repository).existsByEmail(request.newEmail());
            doReturn(true).when(repository).existsByOverrideEmail(request.newEmail());
            doReturn(true).when(passwordEncoder).matches(PASSWORD, testUser.getPassword());
            doReturn(testUser).when(repository).save(testUser);
            doReturn(token).when(mailVerificationService).requestEmailChange(testUser);

            String result = userService.changeEmail(customUserDetails, request, Locale.ENGLISH);

            assertThat(result).isEqualTo(request.newEmail());
            verify(repository).findByEmail(USER_EMAIL);
            verify(repository).existsByEmail(request.newEmail());
            verify(repository).existsByOverrideEmail(request.newEmail());
            verify(passwordEncoder).matches(PASSWORD, testUser.getPassword());
            verify(repository).save(testUser);
            verify(mailVerificationService).requestEmailChange(testUser);
            verify(publisher).publishEvent(any(OnChangeEmailEvent.class));
        } finally {
            testUser.setOverrideEmail(null);
        }
    }

    @Test
    @DisplayName("Должен запретить смену email, если адрес уже занят")
    void changeEmail_EmailAlreadyUsed_ThrowException() {
        ChangeEmail request = new ChangeEmail("taken@mail.ru", PASSWORD);

        doReturn(Optional.of(testUser)).when(repository).findByEmail(USER_EMAIL);
        doReturn(true).when(repository).existsByEmail(request.newEmail());

        assertThatThrownBy(() -> userService.changeEmail(customUserDetails, request, Locale.ENGLISH))
                .isInstanceOf(EmailAlreadyInUseException.class);

        verify(repository).findByEmail(USER_EMAIL);
        verify(repository).existsByEmail(request.newEmail());
        verify(passwordEncoder, never()).matches(anyString(), anyString());
        verify(repository, never()).save(any(User.class));
        verify(mailVerificationService, never()).requestEmailChange(any(User.class));
        verify(publisher, never()).publishEvent(any());
    }

    @Test
    @DisplayName("Должен запретить смену email, если адрес уже используется как overrideEmail")
    void changeEmail_OverrideEmailAlreadyUsed_ThrowException() {
        ChangeEmail request = new ChangeEmail("taken-override@mail.ru", PASSWORD);

        doReturn(Optional.of(testUser)).when(repository).findByEmail(USER_EMAIL);
        doReturn(false).when(repository).existsByEmail(request.newEmail());
        doReturn(true).when(repository).existsByOverrideEmail(request.newEmail());

        assertThatThrownBy(() -> userService.changeEmail(customUserDetails, request, Locale.ENGLISH))
                .isInstanceOf(EmailAlreadyInUseException.class);

        verify(repository).findByEmail(USER_EMAIL);
        verify(repository).existsByEmail(request.newEmail());
        verify(repository).existsByOverrideEmail(request.newEmail());
        verify(passwordEncoder, never()).matches(anyString(), anyString());
        verify(repository, never()).save(any(User.class));
        verify(mailVerificationService, never()).requestEmailChange(any(User.class));
        verify(publisher, never()).publishEvent(any());
    }

    @Test
    @DisplayName("Должен запретить смену email при неверном пароле")
    void changeEmail_WrongPassword_ThrowException() {
        ChangeEmail request = new ChangeEmail("new@mail.ru", PASSWORD);

        doReturn(Optional.of(testUser)).when(repository).findByEmail(USER_EMAIL);
        doReturn(false).when(repository).existsByEmail(request.newEmail());
        doReturn(false).when(passwordEncoder).matches(PASSWORD, testUser.getPassword());

        assertThatThrownBy(() -> userService.changeEmail(customUserDetails, request, Locale.ENGLISH))
                .isInstanceOf(WrongCredentials.class);

        verify(repository).findByEmail(USER_EMAIL);
        verify(repository).existsByEmail(request.newEmail());
        verify(passwordEncoder).matches(PASSWORD, testUser.getPassword());
        verify(repository, never()).save(any(User.class));
        verify(mailVerificationService, never()).requestEmailChange(any(User.class));
        verify(publisher, never()).publishEvent(any());
    }

    @Test
    @DisplayName("Должен успешно обновить настройки пользователя")
    void updateSettings_ValidData_ReturnUserWithSettingsDtoResponse() {
        // given
        UserSettingsDTORequest settingsRequest = new UserSettingsDTORequest(
                30, 20, 10, 5
        );

        UserWithSettingsDtoResponse expectedResponse = new UserWithSettingsDtoResponse(
                USER_ID, USER_USERNAME, USER_EMAIL, testUser.getRole(),
                testUser.getCreatedAt(), testUser.isVerified(), settingsRequest.pomodoroMinutes(),
                settingsRequest.longBreakMinutes(), settingsRequest.shortBreakMinutes(),
                settingsRequest.longBreakInterval()
        );

        doReturn(Optional.of(testUser)).when(repository).findById(USER_ID);
        doReturn(testSettings).when(settingsService).updateUserSettings(USER_ID, settingsRequest);
        doReturn(expectedResponse).when(userMapper).toResponse(testUser, testSettings);

        // when
        UserWithSettingsDtoResponse response = userService.updateSettings(
                customUserDetails, settingsRequest
        );

        // then
        assertNotNull(response);
        assertThat(response).isEqualTo(expectedResponse);
        assertThat(testUser.getSettings()).isEqualTo(testSettings);

        verify(repository).findById(USER_ID);
        verify(settingsService).updateUserSettings(USER_ID, settingsRequest);
        verify(userMapper).toResponse(testUser, testSettings);
    }

    @Test
    @DisplayName("Должен выбросить NotFoundException при обновлении настроек несуществующего пользователя")
    void updateSettings_UserNotFound_ThrowNotFoundException() {

        UserSettingsDTORequest settingsRequest = new UserSettingsDTORequest(
                30, 20, 10, 5
        );

        doReturn(Optional.empty()).when(repository).findById(USER_ID);

        assertThatThrownBy(() -> userService.updateSettings(customUserDetails, settingsRequest))
                .isInstanceOf(NotFoundException.class);

        verify(repository).findById(USER_ID);
        verify(settingsService, never()).updateUserSettings(any(), any());
        verify(userMapper, never()).toResponse(any(), any());
    }

    @Test
    @DisplayName("Должен успешно получить пользователя по ID из CustomUserDetails")
    void getById_ValidUserDetails_ReturnUserDTOResponse() {
        // given
        UserDTOResponse expectedResponse = new UserDTOResponse(
                USER_ID, USER_USERNAME, USER_EMAIL, testUser.getRole(),
                testUser.getCreatedAt(), testUser.isVerified()
        );

        doReturn(Optional.of(testUser)).when(repository).findById(USER_ID);
        doReturn(expectedResponse).when(userMapper).toResponse(testUser);

        // when
        UserDTOResponse response = userService.getById(customUserDetails);

        // then
        assertNotNull(response);
        assertThat(response).isEqualTo(expectedResponse);

        verify(repository).findById(USER_ID);
        verify(userMapper).toResponse(testUser);
    }

    @Test
    @DisplayName("Должен выбросить NotFoundException при получении несуществующего пользователя")
    void getById_UserNotFound_ThrowNotFoundException() {
        doReturn(Optional.empty()).when(repository).findById(USER_ID);

        assertThatThrownBy(() -> userService.getById(customUserDetails))
                .isInstanceOf(NotFoundException.class);

        verify(repository).findById(USER_ID);
        verify(userMapper, never()).toResponse(any());
    }

    @Test
    @DisplayName("Должен успешно получить userId из CustomUserDetails")
    void getUserIdFromUserDetails_CustomUserDetails_ReturnUserId() {
        CustomUserDetails userDetails = customUserDetails;

        Long result = userService.getUserIdFromUserDetails(userDetails);

        assertThat(result).isEqualTo(USER_ID);
    }

    @Test
    @DisplayName("Должен успешно получить userId из TokenUser")
    void getUserIdFromUserDetails_TokenUser_ReturnUserId() {
        doReturn(Optional.of(testUser)).when(repository).findByEmail(USER_EMAIL);

        Long result = userService.getUserIdFromUserDetails(tokenUser);

        assertThat(result).isEqualTo(USER_ID);
        verify(repository).findByEmail(USER_EMAIL);
    }

    @Test
    @DisplayName("Должен выбросить RuntimeException для неизвестного типа UserDetails")
    void getUserIdFromUserDetails_InvalidUserDetails_ThrowRuntimeException() {
        UserDetails invalidDetails = mock(UserDetails.class);

        assertThatThrownBy(() -> userService.getUserIdFromUserDetails(invalidDetails))
                .isInstanceOf(RuntimeException.class);

        verify(repository, never()).findByEmail(any());
    }

    @Test
    @DisplayName("Успешное сохранение фото в MinIO")
    void uploadPhoto_ValidFile_Success() {
        // given
        MultipartFile file = new MockMultipartFile(
                "file",
                "avatar.png",
                "image/png",
                "fake image content".getBytes()
        );
        String objectName = "users/1/avatar";

        doReturn(Optional.of(testUser)).when(repository).findByEmail(USER_EMAIL);
        doReturn(objectName).when(photoStorageService).upload(file, USER_ID);
        doReturn(testUser).when(repository).save(testUser);

        // when
        String result = userService.uploadPhoto(customUserDetails, file);

        // then
        assertThat(result).isEqualTo(objectName);
        verify(repository).findByEmail(USER_EMAIL);
        verify(photoStorageService).upload(file, USER_ID);
        verify(repository).save(testUser);
    }

    @Test
    @DisplayName("Не успешное сохранение фото в MinIO, не удалось обновить пользователя")
    void uploadPhoto_ValidFile_FailedToUpdateUser() {
        // given
        MultipartFile file = new MockMultipartFile(
                "file",
                "avatar.png",
                "image/png",
                "fake image content".getBytes()
        );
        String objectName = "users/1/avatar";

        doReturn(Optional.of(testUser)).when(repository).findByEmail(USER_EMAIL);
        doReturn(objectName).when(photoStorageService).upload(file, USER_ID);
        doThrow(new RuntimeException("Failed to update user")).when(repository).save(testUser);

        // when & then
        assertThatThrownBy(() -> userService.uploadPhoto(customUserDetails, file))
                .isInstanceOf(BusinessException.class);

        verify(repository).findByEmail(USER_EMAIL);
        verify(photoStorageService).upload(file, USER_ID);
        verify(repository).save(testUser);
        verify(photoStorageService).remove(objectName);
    }

    @Test
    @DisplayName("Не успешное сохранение фото в MinIO, неверный формат")
    void uploadPhoto_InvalidFile_ThrowUnsupportedFileType() {
        // given
        testUser.setAvatar(null);
        MultipartFile file = new MockMultipartFile(
                "file",
                "avatar.txt",
                "text/plain",
                "not an image".getBytes()
        );

        // when & then
        assertThatThrownBy(() -> userService.uploadPhoto(customUserDetails, file))
                .isInstanceOf(UnsupportedFileType.class);

        verify(repository, never()).findByEmail(any());
        verify(photoStorageService, never()).upload(any(), any());
        verify(repository, never()).save(any());
        verify(photoStorageService, never()).remove(any());
    }

    @Test
    @DisplayName("Успешное получение фотографии")
    void getPhoto_ValidUserWithPhoto_ReturnPhotoDTO() {
        // given
        String objectName = "users/1/avatar";
        PhotoDTO expectedResponse = new PhotoDTO("image/png", null);
        testUser.setAvatar(objectName);
        InputStream inputStream = new ByteArrayInputStream("fake image".getBytes());

        doReturn(Optional.of(testUser)).when(repository).findByEmail(USER_EMAIL);
        doReturn(inputStream).when(photoStorageService).get(objectName);
        doReturn("image/png").when(photoStorageService).getContentType(objectName);

        // when
        PhotoDTO response = userService.getPhoto(customUserDetails);

        // then
        assertNotNull(response);
        assertThat(response.contentType()).isEqualTo(expectedResponse.contentType());
        assertThat(response.inputStream()).isSameAs(inputStream);

        verify(repository).findByEmail(USER_EMAIL);
        verify(photoStorageService).get(objectName);
        verify(photoStorageService).getContentType(objectName);
    }

    @Test
    @DisplayName("Получить фото не удалось, так как пользователь не имеет фото")
    void getPhoto_UserWithoutPhoto_ReturnNull() {
        // given
        testUser.setAvatar(null);
        doReturn(Optional.of(testUser)).when(repository).findByEmail(USER_EMAIL);

        // when
        PhotoDTO response = userService.getPhoto(customUserDetails);

        // then
        assertNull(response);
        verify(repository).findByEmail(USER_EMAIL);
        verify(photoStorageService, never()).get(any());
        verify(photoStorageService, never()).getContentType(any());
    }

    @Test
    @DisplayName("Получить фото не удалось, так как S3 вернул пустой InputStream")
    void getPhoto_S3ReturnsNullInputStream_ReturnNull() {
        // given
        String objectName = "users/1/avatar";
        testUser.setAvatar(objectName);

        doReturn(Optional.of(testUser)).when(repository).findByEmail(USER_EMAIL);
        doReturn(null).when(photoStorageService).get(objectName);

        // when
        PhotoDTO response = userService.getPhoto(customUserDetails);

        // then
        assertNull(response);
        verify(repository).findByEmail(USER_EMAIL);
        verify(photoStorageService).get(objectName);
        verify(photoStorageService, never()).getContentType(any());
    }

    @Test
    @DisplayName("Удаление фотографии, когда аватар существует")
    void removePhoto_UserHasAvatar_RemoveFromStorage() {
        // given
        String objectName = "users/1/avatar";
        testUser.setAvatar(objectName);

        doReturn(Optional.of(testUser)).when(repository).findByEmail(USER_EMAIL);

        // when
        userService.removePhoto(customUserDetails);

        // then
        verify(repository).findByEmail(USER_EMAIL);
        verify(photoStorageService).remove(objectName);
        verify(repository).save(testUser);
        assertThat(testUser.getAvatar()).isNull();
    }

    @Test
    @DisplayName("Удаление фотографии, когда аватара нет")
    void removePhoto_UserWithoutAvatar_DoNothing() {
        // given
        testUser.setAvatar(null);
        doReturn(Optional.of(testUser)).when(repository).findByEmail(USER_EMAIL);

        // when
        userService.removePhoto(customUserDetails);

        // then
        verify(repository).findByEmail(USER_EMAIL);
        verify(photoStorageService, never()).remove(any());
        verify(repository, never()).save(any());
    }
}
