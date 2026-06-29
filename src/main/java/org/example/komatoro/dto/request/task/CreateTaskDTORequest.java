package org.example.komatoro.dto.request.task;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * DTO запроса для создания задачи.
 * @param title
 * @param description
 */
public record CreateTaskDTORequest(
        @NotBlank(message = "{validation.not_blank}")
        @Size(min = 1, max = 200, message = "{validation.size.between}")
        String title,

        @Size(max = 2000, message = "{validation.size.max}")
        String description
) {
}
