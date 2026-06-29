package org.example.komatoro.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.komatoro.dto.request.user.ChangeEmail;
import org.example.komatoro.dto.request.user.UserCreateDTORequest;
import org.example.komatoro.dto.request.userSettings.UserSettingsDTORequest;
import org.example.komatoro.mail.sender.IMailSender;
import org.example.komatoro.model.Role;
import org.example.komatoro.repository.IEmailVerificationTokenRepository;
import org.example.komatoro.repository.IUserRepository;
import org.example.komatoro.utils.JwtTestUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.transaction.TestTransaction;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.example.komatoro.service.IPhotoStorageService;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import software.amazon.awssdk.services.s3.S3Client;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@Transactional
@SpringBootTest
@AutoConfigureMockMvc(printOnlyOnFailure = false)
class UserControllerIT {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    JwtTestUtil jwtTestUtil;

    @Autowired
    ObjectMapper objectMapper;

    @Autowired
    IUserRepository userRepository;

    @Autowired
    IEmailVerificationTokenRepository emailVerificationTokenRepository;

    @Autowired
    PasswordEncoder passwordEncoder;

    @MockitoBean IMailSender mailSender;
    @MockitoBean IPhotoStorageService photoStorageService;
    @MockitoBean S3Client s3Client;

    @Test
    void registration_RequestIsValid_ReturnUserDto() throws Exception{
        UserCreateDTORequest user = new UserCreateDTORequest(
                "User",
                "Passworf25",
                "ksdjbs@mail.ru",
                Role.USER
        );

        var requestBuilder = MockMvcRequestBuilders.post("/api/v1/users/registration")
                .contentType(MediaType.APPLICATION_JSON_VALUE)
                .content(objectMapper.writeValueAsString(user));

        mockMvc.perform(requestBuilder)
                .andDo(print())
                .andExpectAll(
                        status().isOk(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON_VALUE)
                );
    }

    @Test
    void registration_AllFieldsAreInvalid_ReturnException() throws Exception {
        UserCreateDTORequest request = new UserCreateDTORequest(
                "",
                "",
                "",
                null
        );

        var requestBuilder = MockMvcRequestBuilders.post("/api/v1/users/registration")
                .contentType(MediaType.APPLICATION_JSON_VALUE)
                .content(objectMapper.writeValueAsString(request));

        mockMvc.perform(requestBuilder)
                .andDo(print())
                .andExpectAll(
                        status().isBadRequest(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON_VALUE),
                        jsonPath("$.error").value("Validation failed"),
                        jsonPath("$.errors.length()").value(4)
                );
    }

    @ParameterizedTest
    @CsvSource({
            "username, , Username is required",
            "password, , Password is required",
            "email, , Email is required"
    })
    void registration_WithRequiredFieldIsBlankOrNull_ReturnException(
            String fieldName, String value, String expectedMessage
    ) throws Exception{

        UserCreateDTORequest invalidUser = new UserCreateDTORequest(
                fieldName.equals("username") ? value : "User",
                fieldName.equals("password") ? value : "Passworf25",
                fieldName.equals("email") ? value : "ksdjbs@mail.ru",
                Role.USER
        );

        var requestBuilder = MockMvcRequestBuilders.post("/api/v1/users/registration")
                        .contentType(MediaType.APPLICATION_JSON_VALUE)
                        .content(objectMapper.writeValueAsString(invalidUser));

        mockMvc.perform(requestBuilder)
                .andDo(print())
                .andExpectAll(
                        status().isBadRequest(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON_VALUE),
                        jsonPath("$.status").value(400),
                        jsonPath("$.error").value("Validation failed"),
                        jsonPath("$.errors.length()").value(1),
                        jsonPath("$.path").value("/api/v1/users/registration")
                );
    }

    @Test
    void registration_EmailInvalid_ReturnException() throws Exception{
        var requestBuilder = MockMvcRequestBuilders.post("/api/v1/users/registration")
                .contentType(MediaType.APPLICATION_JSON_VALUE)
                .content("""
                        {
                            "username": "User",
                            "password": "Passworf25",
                            "email": "hdfgjer",
                            "role": "USER"
                        }
                        """);

        mockMvc.perform(requestBuilder)
                .andDo(print())
                .andExpectAll(
                        status().isBadRequest(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON_VALUE),
                        jsonPath("$.status").value(400),
                        jsonPath("$.error").value("Validation failed"),
                        jsonPath("$.errors.length()").value(1),
                        jsonPath("$.errors.email").exists(),
                        jsonPath("$.path").value("/api/v1/users/registration")
                );
    }

    @Test
    void registration_PasswordInvalid_ReturnException() throws Exception{
        var requestBuilder = MockMvcRequestBuilders.post("/api/v1/users/registration")
                .contentType(MediaType.APPLICATION_JSON_VALUE)
                .content("""
                        {
                            "username": "User",
                            "password": "kdfhvbd",
                            "email": "hdfgjer@mail.ru",
                            "role": "USER"
                        }
                        """);

        mockMvc.perform(requestBuilder)
                .andDo(print())
                .andExpectAll(
                        status().isBadRequest(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON_VALUE),
                        jsonPath("$.status").value(400),
                        jsonPath("$.error").value("Validation failed"),
                        jsonPath("$.errors.length()").value(1),
                        jsonPath("$.errors.password").exists(),
                        jsonPath("$.path").value("/api/v1/users/registration")
                );
    }

    @Test
    void registration_PasswordTooSmall_ReturnException() throws Exception{
        var requestBuilder = MockMvcRequestBuilders.post("/api/v1/users/registration")
                .contentType(MediaType.APPLICATION_JSON_VALUE)
                .content("""
                        {
                            "username": "User",
                            "password": "kdf",
                            "email": "hdfgjer@mail.ru",
                            "role": "USER"
                        }
                        """);

        mockMvc.perform(requestBuilder)
                .andDo(print())
                .andExpectAll(
                        status().isBadRequest(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON_VALUE),
                        jsonPath("$.status").value(400),
                        jsonPath("$.error").value("Validation failed"),
                        jsonPath("$.errors.length()").value(1),
                        jsonPath("$.errors.password").exists(),
                        jsonPath("$.path").value("/api/v1/users/registration")
                );
    }

    @Test
    void registration_UsernameTooSmall_ReturnException() throws Exception{
        var requestBuilder = MockMvcRequestBuilders.post("/api/v1/users/registration")
                .contentType(MediaType.APPLICATION_JSON_VALUE)
                .content("""
                        {
                            "username": "U",
                            "password": "dfnbdk34",
                            "email": "hdfgjer@mail.ru",
                            "role": "USER"
                        }
                        """);

        mockMvc.perform(requestBuilder)
                .andDo(print())
                .andExpectAll(
                        status().isBadRequest(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON_VALUE),
                        jsonPath("$.status").value(400),
                        jsonPath("$.error").value("Validation failed"),
                        jsonPath("$.errors.length()").value(1),
                        jsonPath("$.errors.username").exists(),
                        jsonPath("$.path").value("/api/v1/users/registration")
                );
    }

    @Test
    @Sql({"/sql/users.sql", "/sql/user_settings.sql"})
    void updateSettings_RequestIsValid_ReturnUserWithSettingDto() throws Exception{
        String token = jwtTestUtil.generateAccessTokenString("kolin@mail.ru");
        UserSettingsDTORequest request = new UserSettingsDTORequest(30,30,10,2);

        var requestBuilder = MockMvcRequestBuilders.post("/api/v1/users/updateSettings")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON_VALUE)
                .content(objectMapper.writeValueAsString(request));

        mockMvc.perform(requestBuilder)
                .andDo(print())
                .andExpectAll(
                        status().isOk(),
                        content().contentType(MediaType.APPLICATION_JSON_VALUE),
                        jsonPath("$.id").value(1),
                        jsonPath("$.email").value("kolin@mail.ru")
                );
    }

    @ParameterizedTest
    @CsvSource({
            "pomodoroMinutes, 9",
            "pomodoroMinutes, 481",
            "longBreakMinutes, 4",
            "longBreakMinutes, 241",
            "shortBreakMinutes, 4",
            "shortBreakMinutes, 121",
            "longBreakInterval, 1",
            "longBreakInterval, 25"
    })
    void updateSettings_MinMaxValueInvalid_ReturnException(String fieldName, String value) throws Exception{
        String token = jwtTestUtil.generateAccessTokenString("kolin@mail.ru");

        UserSettingsDTORequest request = new UserSettingsDTORequest(
                fieldName.equals("pomodoroMinutes") ? Integer.parseInt(value) : 30,
                fieldName.equals("longBreakMinutes") ? Integer.parseInt(value) : 20,
                fieldName.equals("shortBreakMinutes") ? Integer.parseInt(value) : 10,
                fieldName.equals("longBreakInterval") ? Integer.parseInt(value) : 5
        );

        var requestBuilder = MockMvcRequestBuilders.post("/api/v1/users/updateSettings")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON_VALUE)
                .content(objectMapper.writeValueAsString(request));

        mockMvc.perform(requestBuilder)
                .andDo(print())
                .andExpectAll(
                        status().isBadRequest(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON_VALUE),
                        jsonPath("$.error").value("Validation failed"),
                        jsonPath("$.errors.length()").value(1),
                        jsonPath("$.path").value("/api/v1/users/updateSettings")
                );
    }

    @Test
    @Sql({"/sql/users.sql", "/sql/email_verification_token.sql"})
    void confirmEmail_Success() throws Exception {
        try {
            var requestBuilder = MockMvcRequestBuilders.get("/api/v1/users/email/confirm?token=token123");

            mockMvc.perform(requestBuilder.header("Accept-Language", "en"))
                    .andDo(print())
                    .andExpectAll(
                            status().isOk(),
                            content().string("Email confirmed successfully")
                    );

            TestTransaction.flagForCommit();
            TestTransaction.end();

            assertThat(userRepository.findById(1L).orElseThrow().isVerified()).isTrue();
            assertThat(emailVerificationTokenRepository.findByToken("token123").orElseThrow().getStatus().name())
                    .isEqualTo("VERIFIED");
        } finally {
            cleanupEmailState();
        }
    }

    @Test
    @Sql({"/sql/users.sql", "/sql/email_verification_token_expired.sql"})
    void confirmEmail_TokenExpired() throws Exception {

        var requestBuilder = MockMvcRequestBuilders.get("/api/v1/users/email/confirm?token=token123");

        mockMvc.perform(requestBuilder.header("Accept-Language", "en"))
                .andDo(print())
                .andExpectAll(
                        status().isBadRequest(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON_VALUE),
                        jsonPath("$.code").value("TOKEN_EXPIRED")
                );
    }

    @Test
    @Sql({"/sql/users.sql", "/sql/email_verification_token.sql"})
    void resendEmailToken_Success() throws Exception {
        try {
            var requestBuilder = MockMvcRequestBuilders.patch("/api/v1/users/email/resend")
                    .header("Authorization", "Bearer " + jwtTestUtil.generateAccessTokenString("kolin@mail.ru"))
                    .header("Accept-Language", "en")
                    .contentType(MediaType.TEXT_PLAIN)
                    .content("kolin@mail.ru");

            mockMvc.perform(requestBuilder)
                    .andDo(print())
                    .andExpectAll(
                            status().isOk(),
                            content().string("Email token resent successfully")
                    );

            TestTransaction.flagForCommit();
            TestTransaction.end();

            verify(mailSender).sendConfirmationEmail(
                    eq("kolin@mail.ru"),
                    contains("/api/v1/users/email/confirm?token="),
                    eq("Email verification")
            );
        } finally {
            cleanupEmailState();
        }
    }

    @Test
    @Sql({"/sql/users.sql"})
    void changeEmail_Success() throws Exception {
        ChangeEmail request = new ChangeEmail("new@mail.ru", "kshdbw734b342bt");
        try {
            userRepository.findById(1L).ifPresent(user -> {
                user.setPassword(passwordEncoder.encode("kshdbw734b342bt"));
                userRepository.save(user);
            });

            var requestBuilder = MockMvcRequestBuilders.patch("/api/v1/users/email/change")
                    .header("Authorization", "Bearer " + jwtTestUtil.generateAccessTokenString("kolin@mail.ru"))
                    .header("Accept-Language", "en")
                    .contentType(MediaType.APPLICATION_JSON_VALUE)
                    .content(objectMapper.writeValueAsString(request));

            mockMvc.perform(requestBuilder)
                    .andDo(print())
                    .andExpectAll(
                            status().isAccepted(),
                            content().string("Your email is ready for changing to: new@mail.ru. To confirm it, check your email")
                    );

            TestTransaction.flagForCommit();
            TestTransaction.end();

            verify(mailSender).sendConfirmationEmail(
                    eq("new@mail.ru"),
                    contains("/api/v1/users/email/confirm?token="),
                    eq("Email change")
            );
            assertThat(userRepository.findById(1L).orElseThrow().getOverrideEmail()).isEqualTo("new@mail.ru");
        } finally {
            cleanupEmailState();
        }
    }

    @Test
    @Sql({"/sql/users.sql", "/sql/user_avatar.sql"})
    void getAvatar_Success() throws Exception {
        byte[] photoBytes = "fake image".getBytes(StandardCharsets.UTF_8);
        InputStream photoStream = new ByteArrayInputStream(photoBytes);

        doReturn(photoStream).when(photoStorageService).get("users/1/avatar");
        doReturn("image/png").when(photoStorageService).getContentType("users/1/avatar");

        var requestBuilder = MockMvcRequestBuilders.get("/api/v1/users/avatar")
                .header("Authorization", "Bearer " + jwtTestUtil.generateAccessTokenString("kolin@mail.ru"))
                .header("Accept-Language", "en");

        mockMvc.perform(requestBuilder)
                .andDo(print())
                .andExpectAll(
                        status().isOk(),
                        content().contentType("image/png"),
                        content().bytes(photoBytes)
                );
    }

    @Test
    @Sql({"/sql/users.sql"})
    void getAvatar_UserWithoutAvatar_ReturnNoContent() throws Exception {
        var requestBuilder = MockMvcRequestBuilders.get("/api/v1/users/avatar")
                .header("Authorization", "Bearer " + jwtTestUtil.generateAccessTokenString("kolin@mail.ru"))
                .header("Accept-Language", "en");

        mockMvc.perform(requestBuilder)
                .andDo(print())
                .andExpectAll(
                        status().isNoContent()
                );
    }

    @Test
    @Sql({"/sql/users.sql"})
    void uploadAvatar_Success() throws Exception {
        byte[] photoBytes = "fake image".getBytes(StandardCharsets.UTF_8);
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "avatar.png",
                "image/png",
                photoBytes
        );

        doReturn("users/1/avatar").when(photoStorageService).upload(any(), eq(1L));

        var requestBuilder = MockMvcRequestBuilders.multipart("/api/v1/users/avatar")
                .file(file)
                .header("Authorization", "Bearer " + jwtTestUtil.generateAccessTokenString("kolin@mail.ru"))
                .header("Accept-Language", "en");

        mockMvc.perform(requestBuilder)
                .andDo(print())
                .andExpectAll(
                        status().isOk(),
                        content().string("Avatar uploaded successfully: users/1/avatar")
                );

        verify(photoStorageService).upload(any(), eq(1L));
        assertThat(userRepository.findById(1L).orElseThrow().getAvatar()).isEqualTo("users/1/avatar");
    }

    @Test
    @Sql({"/sql/users.sql"})
    void uploadAvatar_InvalidFile_ReturnBadRequest() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "avatar.txt",
                "text/plain",
                "not an image".getBytes(StandardCharsets.UTF_8)
        );

        var requestBuilder = MockMvcRequestBuilders.multipart("/api/v1/users/avatar")
                .file(file)
                .header("Authorization", "Bearer " + jwtTestUtil.generateAccessTokenString("kolin@mail.ru"))
                .header("Accept-Language", "en");

        mockMvc.perform(requestBuilder)
                .andDo(print())
                .andExpectAll(
                        status().isBadRequest(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON_VALUE),
                        jsonPath("$.code").value("UNSUPPORTED_FILE_TYPE")
                );

        verify(photoStorageService, never()).upload(any(), any());
    }

    @Test
    @Sql({"/sql/users.sql", "/sql/user_avatar.sql"})
    void deleteAvatar_Success() throws Exception {
        var requestBuilder = MockMvcRequestBuilders.delete("/api/v1/users/avatar")
                .header("Authorization", "Bearer " + jwtTestUtil.generateAccessTokenString("kolin@mail.ru"))
                .header("Accept-Language", "en");

        mockMvc.perform(requestBuilder)
                .andDo(print())
                .andExpectAll(
                        status().isOk(),
                        content().string("Avatar deleted successfully")
                );

        verify(photoStorageService).remove("users/1/avatar");
        assertThat(userRepository.findById(1L).orElseThrow().getAvatar()).isNull();
    }

    @Test
    @Sql({"/sql/users.sql"})
    void deleteAvatar_UserWithoutAvatar_ReturnOk() throws Exception {
        var requestBuilder = MockMvcRequestBuilders.delete("/api/v1/users/avatar")
                .header("Authorization", "Bearer " + jwtTestUtil.generateAccessTokenString("kolin@mail.ru"))
                .header("Accept-Language", "en");

        mockMvc.perform(requestBuilder)
                .andDo(print())
                .andExpectAll(
                        status().isOk(),
                        content().string("Avatar deleted successfully")
                );

        verify(photoStorageService, never()).remove(any());
        assertThat(userRepository.findById(1L).orElseThrow().getAvatar()).isNull();
    }

    private void cleanupEmailState() {
        emailVerificationTokenRepository.deleteAll();
        userRepository.deleteById(1L);
    }
}
