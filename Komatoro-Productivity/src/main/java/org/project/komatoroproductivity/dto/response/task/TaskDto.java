package org.project.komatoroproductivity.dto.response.task;

import java.time.Instant;

public record TaskDto(
        Long taskId,
        Long folderId,
        String title,
        String description,
        boolean isActive,
        Instant createdAt,
        Instant completedAt,
        Instant updatedAt
) {
}
