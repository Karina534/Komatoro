package org.project.komatoroproductivity.dto.response.folder;

import org.project.komatoroproductivity.dto.response.task.TaskDto;

import java.time.Instant;
import java.util.List;

public record FolderWithTasks(
        String folderTitle,
        String color,
        Integer taskLimit,
        Instant createdAt,
        Instant updatedAt,
        List<TaskDto> taskDtos
) {
}
