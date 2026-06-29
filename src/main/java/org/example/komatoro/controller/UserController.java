package org.example.komatoro.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.extern.slf4j.Slf4j;
import org.example.komatoro.dto.request.user.ChangeEmail;
import org.example.komatoro.dto.request.user.UserCreateDTORequest;
import org.example.komatoro.dto.request.userSettings.UserSettingsDTORequest;
import org.example.komatoro.dto.response.user.PhotoDTO;
import org.example.komatoro.dto.response.user.UserDTOResponse;
import org.example.komatoro.dto.response.user.UserWithSettingsDtoResponse;
import org.example.komatoro.service.IMailVerificationService;
import org.example.komatoro.service.IUserService;
import org.springframework.context.MessageSource;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.Locale;


@Slf4j
@Validated
@RestController
@RequestMapping("/api/v1/users")
public class UserController {
    private final IUserService userService;
    private final IMailVerificationService mailVerificationService;
    private final MessageSource messageSource;

    public UserController(IUserService userService, IMailVerificationService mailVerificationService, MessageSource messageSource) {
        this.userService = userService;
        this.mailVerificationService = mailVerificationService;
        this.messageSource = messageSource;
    }

    @PostMapping("/registration")
    public ResponseEntity<?> registration(
            @RequestBody @Valid UserCreateDTORequest createDTORequest,
            Locale locale
    ) {

        UserDTOResponse response = userService.registration(createDTORequest, locale);

        return ResponseEntity.ok(response);
    }

    @PostMapping("/updateSettings")
    public ResponseEntity<?> updateSettings(
            @RequestBody @Valid UserSettingsDTORequest request,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        UserWithSettingsDtoResponse response = userService.updateSettings(userDetails, request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/email/confirm")
    public ResponseEntity<?> confirmEmail(
            @RequestParam("token") String token,
            Locale locale
    ) {
        mailVerificationService.confirmEmail(token);
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "plain", StandardCharsets.UTF_8))
                .body(messageSource.getMessage("email.confirmed", null, locale));
    }

    @PatchMapping("/email/resend")
    public ResponseEntity<?> resendEmailToken(
            @AuthenticationPrincipal UserDetails userDetails,
            Locale locale,
            @RequestBody @NotBlank(message = "{validation.not_blank}") @Email(message = "{validation.email}") String email
    ) {
        mailVerificationService.resendEmailToken(userDetails, email, locale);
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "plain", StandardCharsets.UTF_8))
                .body(messageSource.getMessage("email.resent", null, locale));
    }

    @PatchMapping("/email/change")
    public ResponseEntity<?> changeEmail(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestBody @Valid ChangeEmail changeEmail,
            Locale locale
    ){
        String email = userService.changeEmail(userDetails, changeEmail, locale);
        return ResponseEntity.accepted().body(
                messageSource.getMessage("email.change.instructions", new Object[]{email}, locale)
        );
    }

    @GetMapping("/avatar")
    public ResponseEntity<?> getAvatar(
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        PhotoDTO photo = userService.getPhoto(userDetails);
        if (photo == null) {
            return ResponseEntity.noContent().build();
        }

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(photo.contentType() != null
                        ? photo.contentType()
                        : MediaType.APPLICATION_OCTET_STREAM_VALUE))
                .body(new InputStreamResource(photo.inputStream()));
    }

    @PostMapping("/avatar")
    public ResponseEntity<?> uploadAvatar(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam("file") MultipartFile file,
            Locale locale
    ) {
        String name = userService.uploadPhoto(userDetails, file);
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "plain", StandardCharsets.UTF_8))
                .body(messageSource.getMessage("avatar.uploaded", new Object[]{name}, locale));
    }

    @DeleteMapping("/avatar")
    public ResponseEntity<?> deleteAvatar(
            @AuthenticationPrincipal UserDetails userDetails,
            Locale locale
    ) {
        userService.removePhoto(userDetails);
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "plain", StandardCharsets.UTF_8))
                .body(messageSource.getMessage("avatar.deleted", null, locale));
    }
}

