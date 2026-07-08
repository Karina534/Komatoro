package org.project.komatoroproductivity.dto.request.task;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateTask(
        @NotBlank(message = "{validation.not_blank}")
        @Size(min = 1, max = 200, message = "{validation.size.between}")
        String title,
        @Size(max = 2000, message = "{validation.size.max}")
        String description,
        @Min(1)
        Long folderId
) {
}
