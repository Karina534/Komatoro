package org.project.komatoroproductivity.service;

import org.project.komatoroproductivity.model.Folder;
import org.project.komatoroproductivity.model.FolderDailyStats;
import org.project.komatoroproductivity.model.User;

import java.time.LocalDate;

public interface IFolderDailyStatsService {
    FolderDailyStats getOrCreateBasic(User user, Folder folder, LocalDate date);

    void increase(User user,
                  Folder folder,
                  LocalDate date,
                  Integer addPomodoroCount,
                  Integer addFocusMinutes,
                  Integer addInterruptionsCount,
                  Integer addPauseCount,
                  Integer addPauseMinutes);

    void delete(Long userId, Long folderId, LocalDate date);

    FolderDailyStats getForFolder(Long userId, Long folderId, LocalDate date);
}
