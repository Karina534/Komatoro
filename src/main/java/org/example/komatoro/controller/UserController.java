package org.example.komatoro.controller;

import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.example.komatoro.dto.request.user.UserCreateDTORequest;
import org.example.komatoro.dto.request.userSettings.UserSettingsDTORequest;
import org.example.komatoro.dto.response.user.PhotoDTO;
import org.example.komatoro.dto.response.user.UserDTOResponse;
import org.example.komatoro.dto.response.user.UserWithSettingsDtoResponse;
import org.example.komatoro.service.IMailVerificationService;
import org.example.komatoro.service.IUserService;
import org.example.komatoro.service.PhotoStorageService;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Locale;


@Slf4j
@Validated
@RestController
@RequestMapping("/api/v1/users")
public class UserController {
    private final IUserService userService;
    private final IMailVerificationService mailVerificationService;
    private final PhotoStorageService photoStorageService;

    public UserController(IUserService userService, IMailVerificationService mailVerificationService, PhotoStorageService photoStorageService) {
        this.userService = userService;
        this.mailVerificationService = mailVerificationService;
        this.photoStorageService = photoStorageService;
    }

    @PostMapping("/registration")
    public ResponseEntity<?> registration(
            @RequestBody @Valid UserCreateDTORequest createDTORequest
    ) {

        UserDTOResponse response = userService.registration(createDTORequest, Locale.ENGLISH);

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

    @GetMapping("/emailConfirm")
    public ResponseEntity<?> confirmEmail(
            @RequestParam("token") String token
    ) {
        mailVerificationService.verifyEmailToken(token);
        return ResponseEntity.ok("Email confirmed successfully");
    }

    @GetMapping("/emailToken")
    public ResponseEntity<?> resendEmailToken(
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        mailVerificationService.resendEmailToken(userDetails, Locale.ENGLISH);
        return ResponseEntity.ok("Verification email resent successfully");
    }

    @GetMapping("/avatar")
    public ResponseEntity<?> getAvatar(
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        PhotoDTO photo = userService.getPhoto(userDetails);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(photo.contentType() != null
                        ? photo.contentType()
                        : MediaType.APPLICATION_OCTET_STREAM_VALUE))
                .body(new InputStreamResource(photo.inputStream()));
    }

    @PostMapping("/avatar")
    public ResponseEntity<?> uploadAvatar(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam("file") MultipartFile file
    ) {
        boolean saved = userService.uploadPhoto(userDetails, file);
        if (saved) {
            return ResponseEntity.ok("Avatar uploaded successfully");
        }
        return ResponseEntity.ok("Avatar wasn't uploaded");
    }

    @DeleteMapping("/avatar")
    public ResponseEntity<?> deleteAvatar(
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        userService.removePhoto(userDetails);
        return ResponseEntity.ok("Avatar deleted successfully");
    }
}

