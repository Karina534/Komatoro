package org.project.komatoroproductivity.repository;

import org.project.komatoroproductivity.model.FolderDailyStats;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Optional;

public interface IFolderDailyStatsRepo extends JpaRepository<FolderDailyStats, Long> {
    Optional<FolderDailyStats> findByUser_IdAndFolderIdCopyAndDate(Long userId, Long folderIdCopy, LocalDate date);
}
