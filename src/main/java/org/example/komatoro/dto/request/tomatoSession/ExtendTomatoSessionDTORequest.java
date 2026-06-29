package org.example.komatoro.dto.request.tomatoSession;

import jakarta.validation.constraints.Min;

/**
 * DTO для увелечения времени томата
 * @param addMinutes
 */
public record ExtendTomatoSessionDTORequest(
        @Min(value = 1, message = "{validation.minutes.min}")
        Integer addMinutes
) {
}
