package org.example.komatoro.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.komatoro.dto.request.user.ChangeEmail;
import org.example.komatoro.dto.response.user.PhotoDTO;
import org.example.komatoro.dto.response.user.UserDTOResponse;
import org.example.komatoro.dto.response.user.UserWithSettingsDtoResponse;
import org.example.komatoro.exeption.*;
import org.example.komatoro.mail.event.OnChangeEmailEvent;
import org.example.komatoro.mail.event.OnRegistrationCompleteEvent;
import org.example.komatoro.mapper.UserMapper;
import org.example.komatoro.dto.request.user.UserCreateDTORequest;
import org.example.komatoro.dto.request.userSettings.UserSettingsDTORequest;
import org.example.komatoro.model.*;
import org.example.komatoro.repository.IUserRepository;
import org.example.komatoro.security.CustomUserDetails;
import org.example.komatoro.security.jwt.TokenUser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.MessageSource;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.nio.file.AccessDeniedException;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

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
    private final IPhotoStorageService photoStorageService;
    private final IMailVerificationService mailVerificationService;
    private final MessageSource messageSource;

    @Value("${app.base-url}")
    private String appUrl;

    @Override
    public UserDTOResponse registration(UserCreateDTORequest userCreateDTO, Locale locale) {

        Optional<User> user = repository.findByEmail(userCreateDTO.email());
        if (user.isPresent()){
            throw new EmailAlreadyInUseException(userCreateDTO.email());
        }

        User createdUser = userMapper.dtoCreateToEntity(userCreateDTO);
        createdUser.addDailyStats(new UserDailyStats(createdUser));
        createdUser.setSettings(new UserSettings(createdUser));
        createdUser.setPassword(passwordEncoder.encode(createdUser.getPassword()));
        User savedUser = repository.save(createdUser);

        String token = mailVerificationService.generateAndSaveVerificationToken(savedUser,EmailTokenPurpose.MAIN);
        eventPublisher.publishEvent(new OnRegistrationCompleteEvent(savedUser.getEmail(), token, appUrl, locale));

        return userMapper.toResponse(savedUser);
    }

    @Override
    public UserWithSettingsDtoResponse updateSettings(UserDetails userDetails, UserSettingsDTORequest updateSettingsDTO) {
        Long userId = this.getUserIdFromUserDetails(userDetails);
        User user = repository.findById(userId)
                .orElseThrow(() -> new NotFoundException(userId, User.class));

        UserSettings userSettings = settingsService.updateUserSettings(userId, updateSettingsDTO);
        user.setSettings(userSettings);

        return userMapper.toResponse(user, userSettings);
    }

    @Override
    public UserDTOResponse getById(UserDetails userDetails) {
        Long userId = this.getUserIdFromUserDetails(userDetails);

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

    @Override
    public String uploadPhoto(UserDetails userDetails, MultipartFile file) {
        validateFile(file);
        User user = repository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new NotFoundException(userDetails.getUsername(), User.class));

        String name = photoStorageService.upload(file, user.getId());

        try {
            user.setAvatar(name);
            repository.save(user);
            log.info("Updated avatar for user {}: {}", user.getEmail(), name);
            return name;
        } catch (Exception e){
            log.error("Не удалось сохранить ссылку на аватар в базу", e);
            photoStorageService.remove(name);
            throw new S3Exception("file.s3.save.failed");
        }
    }

    @Override
    public PhotoDTO getPhoto(UserDetails userDetails) {
        User user = repository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new NotFoundException(userDetails.getUsername(), User.class));

        String objectName = user.getAvatar();
        if (objectName != null) {
            InputStream inputStream = photoStorageService.get(objectName);
            if (inputStream == null) {
                log.warn("Не удалось получить аватар из хранилища для пользователя {} при существующем objectName: {}", user.getEmail(), objectName);
                return null;
            }

            return new PhotoDTO(photoStorageService.getContentType(objectName), inputStream);
        }
        return null;
    }

    @Override
    public void removePhoto(UserDetails userDetails) {
        User user = repository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new NotFoundException(userDetails.getUsername(), User.class));

        String objectName = user.getAvatar();
        if (objectName != null) {
            photoStorageService.remove(objectName);
            user.setAvatar(null);
            repository.save(user);
            log.info("Removed avatar for user {}", user.getEmail());
        }
    }

    @Override
    public String changeEmail(UserDetails userDetails, ChangeEmail changeEmail, Locale locale) {
        User user = repository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new NotFoundException(userDetails.getUsername(), User.class));
        String newEmail = changeEmail.newEmail();

        if (newEmail.equals(user.getEmail())
                || repository.existsByEmail(newEmail)
                || (repository.existsByOverrideEmail(newEmail) && !newEmail.equals(user.getOverrideEmail()))) {
            throw new EmailAlreadyInUseException(newEmail);
        }

        if (!passwordEncoder.matches(changeEmail.password(), user.getPassword())){
            throw new WrongCredentials("password");
        }

        user.setOverrideEmail(newEmail);
        repository.save(user);

        String token = mailVerificationService.requestEmailChange(user);
        eventPublisher.publishEvent(new OnChangeEmailEvent(newEmail, token, appUrl, locale));

        return newEmail;
    }


    private void validateFile(MultipartFile file){
        Set<String> allowedTypes = Set.of("image/jpeg", "image/png", "image/jpg");
        String contentType = file.getContentType();
        String fileName = file.getOriginalFilename();

        boolean validType = contentType != null && allowedTypes.contains(contentType);
        boolean validName = fileName != null && fileName.matches("(?i).+\\.(jpg|jpeg|png|webp)$");

        if (!validType || !validName){
            throw new UnsupportedFileType();
        }
    }
}
