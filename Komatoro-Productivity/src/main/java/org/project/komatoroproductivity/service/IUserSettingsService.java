package org.project.komatoroproductivity.service;

import org.project.komatoroproductivity.dto.response.user.UserSettings;

public interface IUserSettingsService {
    UserSettings get(Long userId);
    UserSettings createDefault(Long userId);
    org.project.komatoroproductivity.model.UserSettings update(Long userId, org.project.komatoroproductivity.dto.request.user.UserSettings settings);
    void delete(Long userId);
}

