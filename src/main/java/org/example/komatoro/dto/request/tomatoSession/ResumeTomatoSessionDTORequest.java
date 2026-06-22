package org.example.komatoro.dto.request.tomatoSession;

import jakarta.validation.constraints.NotNull;

import java.time.Instant;

/**
 * DTO для продолжения сессии после паузы
 * @param sessionId
 * @param resumeAt
 */
public record ResumeTomatoSessionDTORequest(
        @NotNull(message = "{validation.not_null}")
        Long sessionId,
        @NotNull(message = "{validation.not_null}")
        Instant resumeAt
) {
}
