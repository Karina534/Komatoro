package org.example.komatoro.dto.request.task;

import jakarta.validation.constraints.Size;

/**
 * DTO запроса для частичного обновления задачи (PATCH).
 * @param title
 * @param description
 * @param isActive
 */
public record UpdateTaskDTORequest(
        @Size(min = 1, max = 200, message = "{validation.size.between}")
        String title,

        @Size(max = 2000, message = "{validation.size.max}")
        String description,

        Boolean isActive
){
}
