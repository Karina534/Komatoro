package org.project.komatoroproductivity.dto.response.user;

import java.time.LocalDate;

public record DailyStats(
        LocalDate date,
        Integer pomodoroCount,
        Integer focusMinutes
) {
}
