package org.project.komatoroproductivity.dto.response.folder;

import java.time.Instant;

public record FolderDto(
        Long id,
        String folderTitle,
        String color,
        Integer taskLimit,
        Instant createdAt,
        Instant updatedAt
) {
}
