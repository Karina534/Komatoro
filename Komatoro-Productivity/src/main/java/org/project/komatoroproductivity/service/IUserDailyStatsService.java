package org.project.komatoroproductivity.service;

import org.project.komatoroproductivity.dto.response.user.DailyStats;
import org.project.komatoroproductivity.model.User;
import org.project.komatoroproductivity.model.UserDailyStats;

import java.time.LocalDate;

public interface IUserDailyStatsService {
    UserDailyStats getOrCreateBasic(User user, LocalDate date);
    void increase(User user,
                  LocalDate date,
                  Integer addPomodoroCount,
                  Integer addFocusMinutes,
                  Integer addInterruptionsCount,
                  Integer addPauseCount,
                  Integer addPauseMinutes,
                  Integer addRestTime);
    void delete(Long userId, LocalDate date);
    DailyStats getForUser(Long userId, LocalDate date);
}

