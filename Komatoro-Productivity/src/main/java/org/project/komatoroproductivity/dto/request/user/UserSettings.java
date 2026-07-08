package org.project.komatoroproductivity.dto.request.user;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record UserSettings(
        @Min(value = 10, message = "{validation.minutes.min}")
        @Max(value = 480, message = "{validation.minutes.max}")
        Integer pomodoroMinutes,

        @Min(value = 5, message = "{validation.minutes.min}")
        @Max(value = 240, message = "{validation.minutes.max}")
        Integer longBreakMinutes,

        @Min(value = 5, message = "{validation.minutes.min}")
        @Max(value = 120, message = "{validation.minutes.max}")
        Integer shortBreakMinutes,

        @Min(value = 2, message = "{validation.value.min}")
        @Max(value = 24, message = "{validation.value.max}")
        Integer longBreakInterval
) {
}
