package org.project.komatoroproductivity.dto.response.user;

public record UserSettings(
        Integer pomodoroMinutes,
        Integer longBreakMinutes,
        Integer shortBreakMinutes,
        Integer longBreakInterval
) {
}
