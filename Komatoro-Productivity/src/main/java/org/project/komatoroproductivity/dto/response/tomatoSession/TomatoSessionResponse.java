package org.project.komatoroproductivity.dto.response.tomatoSession;

import org.project.komatoroproductivity.model.TomatoStatus;
import org.project.komatoroproductivity.model.TomatoType;

import java.time.Instant;

public record TomatoSessionResponse(
        Long id,
        Long userId,
        Long taskId,
        TomatoType type,
        Instant createdAt,
        Instant startTime,
        Instant endTime,
        Integer intendedMinutes,
        TomatoStatus status,
        Integer totalActiveMinutes,
        Instant lastResumeTime
) {
}

