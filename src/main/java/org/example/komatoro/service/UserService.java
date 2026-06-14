package org.example.komatoro.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.komatoro.dto.response.user.UserDTOResponse;
import org.example.komatoro.dto.response.user.UserWithSettingsDtoResponse;
import org.example.komatoro.exeption.AccountWithEmailAlreadyExist;
import org.example.komatoro.exeption.NotFoundException;
import org.example.komatoro.exeption.TokenExpiredException;
import org.example.komatoro.mail.OnRegistrationCompleteEvent;
import org.example.komatoro.mapper.UserMapper;
import org.example.komatoro.dto.request.user.UserCreateDTORequest;
import org.example.komatoro.dto.request.userSettings.UserSettingsDTORequest;
import org.example.komatoro.model.EmailVerificationToken;
import org.example.komatoro.model.User;
import org.example.komatoro.model.UserDailyStats;
import org.example.komatoro.model.UserSettings;
import org.example.komatoro.repository.IEmailVerificationTokenRepository;
import org.example.komatoro.repository.IUserRepository;
import org.example.komatoro.security.CustomUserDetails;
import org.example.komatoro.security.jwt.JwtToken;
import org.example.komatoro.security.jwt.TokenUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@RequiredArgsConstructor
@Transactional
@Service
public class UserService implements IUserService{
    private final IUserRepository repository;
    private final IUserSettingsService settingsService;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final ApplicationEventPublisher eventPublisher;
    private final IEmailVerificationTokenRepository emailVerificationTokenRepository;

    @Value("${app.base-url}")
    private String appUrl;

    @Override
    public UserDTOResponse registration(UserCreateDTORequest userCreateDTO, Locale locale) {

        Optional<User> user = repository.findByEmail(userCreateDTO.email());
        if (user.isPresent()){
            throw new AccountWithEmailAlreadyExist();
        }

        User createdUser = userMapper.dtoCreateToEntity(userCreateDTO);
        createdUser.addDailyStats(new UserDailyStats(createdUser));
        createdUser.setSettings(new UserSettings(createdUser));
        createdUser.setPassword(passwordEncoder.encode(createdUser.getPassword()));
        User savedUser = repository.save(createdUser);

        String token = UUID.randomUUID().toString();
        EmailVerificationToken verificationToken = new EmailVerificationToken(
                token,
                Instant.now().plusSeconds(24 * 60 * 60), // токен действителен 24 часа
                savedUser
        );
        emailVerificationTokenRepository.save(verificationToken);

        eventPublisher.publishEvent(new OnRegistrationCompleteEvent(savedUser.getEmail(), token, appUrl, locale));

        return userMapper.toResponse(savedUser);
    }

    @Override
    public UserWithSettingsDtoResponse updateSettings(UserDetails userDetails, UserSettingsDTORequest updateSettingsDTO) {
        Long userId = this.getUserIdFromUserDetails(userDetails);
        log.debug("Try update user {} settings", userId);
        User user = repository.findById(userId)
                .orElseThrow(() -> new NotFoundException(userId, User.class));

        UserSettings userSettings = settingsService.updateUserSettings(userId, updateSettingsDTO);
        user.setSettings(userSettings);

        log.debug("Made userDTO for updating settings in repository for user {}", userId);
        return userMapper.toResponse(user, userSettings);
    }

    @Override
    public UserDTOResponse getById(UserDetails userDetails) {
        Long userId = this.getUserIdFromUserDetails(userDetails);
        log.debug("Try to get user by id {}", userId);
        return userMapper.toResponse(repository.findById(userId)
                .orElseThrow(() -> new NotFoundException(userId, User.class)));
    }

    @Override
    public Long getUserIdFromUserDetails(UserDetails userDetails){
        if (userDetails instanceof CustomUserDetails) {
            return ((CustomUserDetails) userDetails).getUserId();

        } else if (userDetails instanceof TokenUser){
            User user = this.getUserFromUserDetails(userDetails);
            return user.getId();

        } else {
            log.warn("UserDetails is not an instance of CustomUserDetails. Unable to extract user information.");
            throw new RuntimeException("Invalid user details. Not an instance of CustomUserDetails.");
        }
    }

    @Override
    public User getUserFromUserDetails(UserDetails userDetails){
        return repository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new NotFoundException(userDetails.getUsername(), User.class));
    }
}
