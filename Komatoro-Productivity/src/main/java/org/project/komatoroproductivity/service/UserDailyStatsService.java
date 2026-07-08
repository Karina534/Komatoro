package org.project.komatoroproductivity.service;

import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.project.komatoroproductivity.dto.response.user.DailyStats;
import org.project.komatoroproductivity.exception.NotFoundException;
import org.project.komatoroproductivity.model.User;
import org.project.komatoroproductivity.model.UserDailyStats;
import org.project.komatoroproductivity.repository.IUserDailyStatsRepository;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Slf4j
@RequiredArgsConstructor
@Transactional
@Service
public class UserDailyStatsService implements IUserDailyStatsService {
    private static final int OPTIMISTIC_RETRY_ATTEMPTS = 3;
    private final IUserDailyStatsRepository repository;

    @Override
    public UserDailyStats getOrCreateBasic(User user, LocalDate date) {
        return repository.findByUser_IdAndDate(user.getId(), date)
                .orElseGet(() -> {
                    UserDailyStats stats = new UserDailyStats(user);
                    stats.setDate(date);
                    log.info("Created daily stats for userId {} and date {}", user.getId(), date);
                    return repository.save(stats);
                });
    }

    @Override
    public void increase(
            @NotNull User user,
            @NotNull LocalDate date,
            Integer addPomodoroCount,
            Integer addFocusMinutes,
            Integer addInterruptionsCount,
            Integer addPauseCount,
            Integer addPauseMinutes,
            Integer addRestTime) {

        ObjectOptimisticLockingFailureException lastOptimisticFailure = null;
        for (int attempt = 1; attempt <= OPTIMISTIC_RETRY_ATTEMPTS; attempt++) {
            try {
                UserDailyStats dailyStats = getOrCreateBasic(user, date);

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

                if (addRestTime != null) {
                    validateIncrement(addRestTime, "Rest time");
                    dailyStats.setRestTime(dailyStats.getRestTime() + addRestTime);
                }

                log.debug("Updated daily stats for userId {} and date {} on attempt {}", user.getId(), date, attempt);
                repository.saveAndFlush(dailyStats);
                return;
            } catch (ObjectOptimisticLockingFailureException ex) {
                lastOptimisticFailure = ex;
                if (attempt == OPTIMISTIC_RETRY_ATTEMPTS) {
                    log.warn("Optimistic locking failure on attempt {} for userId {} and date {}. No more retries left.",
                            attempt, user.getId(), date);
                    throw ex;
                }
            }
        }

        throw lastOptimisticFailure == null
                ? new IllegalStateException("Stats update failed without optimistic lock exception")
                : lastOptimisticFailure;
    }

    @Override
    public void delete(Long userId, LocalDate date) {
        UserDailyStats dailyStats = repository.findByUser_IdAndDate(userId, date)
                .orElseThrow(() -> new NotFoundException(userId, date, UserDailyStats.class));

        repository.delete(dailyStats);
    }

    @Transactional(readOnly = true)
    @Override
    public DailyStats getForUser(Long userId, LocalDate date) {
        UserDailyStats dailyStats = repository.findByUser_IdAndDate(userId, date)
                .orElseThrow(() -> new NotFoundException(userId, date, UserDailyStats.class));

        return this.convertToResponseDto(dailyStats);
    }

    private void validateIncrement(int increment, String fieldName) {
        if (increment < 0) {
            throw new IllegalArgumentException(fieldName + " increment must be positive");
        }
    }

    private DailyStats convertToResponseDto(UserDailyStats stats) {
        return new DailyStats(
                stats.getDate(),
                stats.getPomodoroCount(),
                stats.getFocusMinutes()
        );
    }
}
