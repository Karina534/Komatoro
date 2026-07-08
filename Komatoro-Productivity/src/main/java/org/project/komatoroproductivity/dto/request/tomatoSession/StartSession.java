package org.project.komatoroproductivity.dto.request.tomatoSession;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record StartSession(
        @Min(0)
        Long taskId,

        // Если null, берем из настроек пользователя
        @Min(value = 2, message = "{validation.minutes.min}")
        @Max(value = 480, message = "{validation.minutes.max}")
        Integer intendedMinutes
) {
}
