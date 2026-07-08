package org.project.komatoroproductivity.repository;

import org.project.komatoroproductivity.model.UserSettings;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface IUserSettingsRepository extends JpaRepository<UserSettings, Long> {
    Optional<UserSettings> findByUser_Id(Long userId);
}

