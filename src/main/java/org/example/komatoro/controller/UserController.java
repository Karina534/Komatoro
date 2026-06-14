package org.example.komatoro.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.example.komatoro.dto.request.user.UserCreateDTORequest;
import org.example.komatoro.dto.request.userSettings.UserSettingsDTORequest;
import org.example.komatoro.dto.response.user.UserDTOResponse;
import org.example.komatoro.dto.response.user.UserWithSettingsDtoResponse;
import org.example.komatoro.mail.OnRegistrationCompleteEvent;
import org.example.komatoro.mapper.UserMapper;
import org.example.komatoro.repository.IUserDailyStatsRepository;
import org.example.komatoro.repository.IUserRepository;
import org.example.komatoro.repository.IUserSettingsRepository;
import org.example.komatoro.service.IMailVerificationService;
import org.example.komatoro.service.IUserService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Locale;


@Slf4j
@Validated
@RestController
@RequestMapping("/api/v1/users")
public class UserController {
    private final IUserService userService;
    private final IMailVerificationService mailVerificationService;

    public UserController(IUserService userService, IMailVerificationService mailVerificationService) {
        this.userService = userService;
        this.mailVerificationService = mailVerificationService;
    }

    @PostMapping("/registration")
    public ResponseEntity<?> registration(
            @RequestBody @Valid  UserCreateDTORequest createDTORequest,
            HttpServletRequest request
    ){

        UserDTOResponse response = userService.registration(createDTORequest, Locale.ENGLISH);

        return ResponseEntity.ok(response);
    }

    @PostMapping("/updateSettings")
    public ResponseEntity<?> updateSettings(
            @RequestBody @Valid UserSettingsDTORequest request,
            @AuthenticationPrincipal UserDetails userDetails
            ){
        UserWithSettingsDtoResponse response = userService.updateSettings(userDetails, request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/emailConfirm")
    public ResponseEntity<?> confirmEmail(
            @RequestParam("token") String token
    ){
        mailVerificationService.verifyEmailToken(token);
        return ResponseEntity.ok("Email confirmed successfully");
    }

    @GetMapping("/emailToken")
    public ResponseEntity<?> resendEmailToken(
            @AuthenticationPrincipal UserDetails userDetails
    ){
        mailVerificationService.resendEmailToken(userDetails, Locale.ENGLISH);
        return ResponseEntity.ok("Verification email resent successfully");
    }
}

