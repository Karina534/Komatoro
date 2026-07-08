package org.project.komatoroproductivity.service;

import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.project.komatoroproductivity.dto.response.user.UserSettings;
import org.project.komatoroproductivity.exception.NotFoundException;
import org.project.komatoroproductivity.model.User;
import org.project.komatoroproductivity.repository.IUserSettingsRepository;
import org.project.komatoroproductivity.repository.IUserRepo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Transactional
@Slf4j
@Service
public class UserSettingsService implements IUserSettingsService{
    private final IUserSettingsRepository repository;
    private final IUserRepo userRepo;

    public UserSettingsService(IUserSettingsRepository repository, IUserRepo userRepo) {
        this.repository = repository;
        this.userRepo = userRepo;
    }

    @Transactional(readOnly = true)
    @Override
    public UserSettings get(Long userId) {
        Optional<org.project.komatoroproductivity.model.UserSettings> fromRepo = repository.findByUser_Id(userId);
        if (fromRepo.isEmpty()){
            return this.convertToResponseDTO(defaultSettings(userId));
        }

        return this.convertToResponseDTO(fromRepo.get());
    }

    @Override
    public UserSettings createDefault(Long userId) {
        return this.convertToResponseDTO(defaultSettings(userId));
    }

    @Override
    public org.project.komatoroproductivity.model.UserSettings update(Long userId, @Valid org.project.komatoroproductivity.dto.request.user.UserSettings settings) {
        org.project.komatoroproductivity.model.UserSettings fromRepo = repository.findByUser_Id(userId)
                .orElseThrow(() -> new NotFoundException(userId, org.project.komatoroproductivity.model.UserSettings.class));

        if (settings.pomodoroMinutes() != null){
            fromRepo.setPomodoroMinutes(settings.pomodoroMinutes());
        }
        if (settings.longBreakMinutes() != null){
            fromRepo.setLongBreakMinutes(settings.longBreakMinutes());
        }
        if (settings.shortBreakMinutes() != null){
            fromRepo.setShortBreakMinutes(settings.shortBreakMinutes());
        }
        if (settings.longBreakInterval() != null){
            fromRepo.setLongBreakInterval(settings.longBreakInterval());
        }

        log.info("Updated user settings for userId {}", userId);
        return repository.save(fromRepo);
    }

    @Override
    public void delete(Long userId) {
        org.project.komatoroproductivity.model.UserSettings fromRepo = repository.findByUser_Id(userId)
                .orElseThrow(() -> new NotFoundException(userId, org.project.komatoroproductivity.model.UserSettings.class));

        repository.delete(fromRepo);
        log.info("Deleted user settings for userId {}", userId);
    }

    protected org.project.komatoroproductivity.model.UserSettings defaultSettings(Long userId){
        User user = userRepo.findById(userId)
                .orElseThrow(() -> new NotFoundException(userId, User.class));
        org.project.komatoroproductivity.model.UserSettings settings = new org.project.komatoroproductivity.model.UserSettings(user);
        return repository.save(settings);
    }

    private UserSettings convertToResponseDTO(org.project.komatoroproductivity.model.UserSettings settings){
        return new UserSettings(
                settings.getPomodoroMinutes(),
                settings.getLongBreakMinutes(),
                settings.getShortBreakMinutes(),
                settings.getLongBreakInterval()
        );
    }
}

