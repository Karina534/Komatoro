package org.project.komatoroproductivity.dto.request.task;

import jakarta.validation.constraints.Min;

import java.util.Optional;

public record MoveTo(
        @Min(0)
        Long folderId
) {
}
