package org.project.komatoroproductivity.dto.response.user;

import org.project.komatoroproductivity.model.Role;

import java.time.Instant;

public record UserWithSettings(
        Long id,
        String username,
        String email,
        Role role,
        Instant createdAt,
        boolean verified,
        Integer pomodoroMinutes,
        Integer longBreakMinutes,
        Integer shortBreakMinutes,
        Integer longBreakInterval
) {
}

