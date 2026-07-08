package org.project.komatoroproductivity.repository;

import org.project.komatoroproductivity.model.UserDailyStats;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface IUserDailyStatsRepository extends JpaRepository<UserDailyStats, Long> {
    Optional<UserDailyStats> findByUser_IdAndDate(Long userId, LocalDate date);
    List<UserDailyStats> findByUser_IdAndDateBetween(Long userId, LocalDate startDate, LocalDate endDate);
}

