package org.project.komatoroproductivity.service;

import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.project.komatoroproductivity.exception.NotFoundException;
import org.project.komatoroproductivity.model.Folder;
import org.project.komatoroproductivity.model.FolderDailyStats;
import org.project.komatoroproductivity.model.User;
import org.project.komatoroproductivity.repository.IFolderDailyStatsRepo;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Slf4j
@RequiredArgsConstructor
@Transactional
@Service
public class FolderDailyStatsService implements IFolderDailyStatsService {
    private static final int OPTIMISTIC_RETRY_ATTEMPTS = 3;
    private final IFolderDailyStatsRepo repository;

    @Override
    public FolderDailyStats getOrCreateBasic(User user, Folder folder, LocalDate date) {
        return repository.findByUser_IdAndFolderIdCopyAndDate(user.getId(), folder.getId(), date)
                .orElseGet(() -> {
                    FolderDailyStats stats = new FolderDailyStats(user, folder.getId(), folder.getTitle());
                    stats.setDate(date);
                    log.info("Created folder daily stats for userId {}, folderId {} and date {}",
                            user.getId(), folder.getId(), date);
                    return repository.save(stats);
                });
    }

    @Override
    public void increase(
            @NotNull User user,
            @NotNull Folder folder,
            @NotNull LocalDate date,
            Integer addPomodoroCount,
            Integer addFocusMinutes,
            Integer addInterruptionsCount,
            Integer addPauseCount,
            Integer addPauseMinutes) {

        ObjectOptimisticLockingFailureException lastOptimisticFailure = null;
        for (int attempt = 1; attempt <= OPTIMISTIC_RETRY_ATTEMPTS; attempt++) {
            try {
                FolderDailyStats dailyStats = getOrCreateBasic(user, folder, date);
                dailyStats.setFolderTitleCopy(folder.getTitle());

                if (addPomodoroCount != null) {
                    validateIncrement(addPomodoroCount, "Pomodoro count");
                    dailyStats.setPomodoroCount(dailyStats.getPomodoroCount() + addPomodoroCount);
                }

                if (addFocusMinutes != null) {
                    validateIncrement(addFocusMinutes, "Focus minutes");
                    dailyStats.setFocusMinutes(dailyStats.getFocusMinutes() + addFocusMinutes);
                }

                if (addInterruptionsCount != null) {
                    validateIncrement(addInterruptionsCount, "Interruptions count");
                    dailyStats.setInterruptionsCount(dailyStats.getInterruptionsCount() + addInterruptionsCount);
                }

                if (addPauseCount != null) {
                    validateIncrement(addPauseCount, "Pause count");
                    dailyStats.setPauseCount(dailyStats.getPauseCount() + addPauseCount);
                }

                if (addPauseMinutes != null) {
                    validateIncrement(addPauseMinutes, "Pause minutes");
                    dailyStats.setPauseMinutes(dailyStats.getPauseMinutes() + addPauseMinutes);
                }

                log.debug("Updated folder daily stats for userId {}, folderId {} and date {} on attempt {}",
                        user.getId(), folder.getId(), date, attempt);
                repository.saveAndFlush(dailyStats);
                return;
            } catch (ObjectOptimisticLockingFailureException ex) {
                lastOptimisticFailure = ex;
                if (attempt == OPTIMISTIC_RETRY_ATTEMPTS) {
                    log.warn("Optimistic locking failure on attempt {} for userId {}, folderId {} and date {}. No more retries left.",
                            attempt, user.getId(), folder.getId(), date);
                    throw ex;
                }
            }
        }

        throw lastOptimisticFailure == null
                ? new IllegalStateException("Folder stats update failed without optimistic lock exception")
                : lastOptimisticFailure;
    }

    @Override
    public void delete(Long userId, Long folderId, LocalDate date) {
        FolderDailyStats dailyStats = repository.findByUser_IdAndFolderIdCopyAndDate(userId, folderId, date)
                .orElseThrow(() -> new NotFoundException(userId + ":" + folderId + ":" + date, FolderDailyStats.class));

        repository.delete(dailyStats);
    }

    @Transactional(readOnly = true)
    @Override
    public FolderDailyStats getForFolder(Long userId, Long folderId, LocalDate date) {
        return repository.findByUser_IdAndFolderIdCopyAndDate(userId, folderId, date)
                .orElseThrow(() -> new NotFoundException(userId + ":" + folderId + ":" + date, FolderDailyStats.class));
    }

    private void validateIncrement(int increment, String fieldName) {
        if (increment < 0) {
            throw new IllegalArgumentException(fieldName + " increment must be positive");
        }
    }
}
