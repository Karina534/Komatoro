package org.example.komatoro.dto.request.tomatoSession;

import jakarta.validation.constraints.NotNull;
import org.example.komatoro.model.TomatoStatus;

/**
 * DTO для завершения томата или прерывания
 * @param status - статус, который будет установлен для томата. Может быть INTERRUPTED или COMPLETED
 */
public record FinishTomatoSessionDTORequest(
        @NotNull(message = "{validation.tomato.status.required}")
        TomatoStatus status
) {
}
