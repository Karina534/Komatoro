package org.project.komatoroproductivity.mapper;

import org.project.komatoroproductivity.dto.request.task.CreateTask;
import org.project.komatoroproductivity.dto.request.task.UpdateTask;
import org.project.komatoroproductivity.dto.response.task.TaskDto;
import org.mapstruct.*;
import org.project.komatoroproductivity.model.Task;

import java.util.List;

@Mapper(componentModel = "spring",
        unmappedTargetPolicy = ReportingPolicy.IGNORE,
        nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface TaskMapper {
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "user", ignore = true)
    @Mapping(target = "folder", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "completedAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "active", constant = "true")
    Task dtoToEntity(CreateTask taskDTORequest);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "user", ignore = true)
    @Mapping(target = "folder", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "completedAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    void updateEntityFromDto(UpdateTask updateDto, @MappingTarget Task task);

    List<TaskDto> toListResponse(List<Task> tasks);

    @Mapping(target = "taskId", source = "id")
    @Mapping(target = "folderId", source = "folder.id")
    @Mapping(target = "title", source = "title")
    @Mapping(target = "description", source = "description")
    @Mapping(target = "isActive", source = "active")
    @Mapping(target = "createdAt", source = "createdAt")
    @Mapping(target = "completedAt", source = "completedAt")
    @Mapping(target = "updatedAt", source = "updatedAt")
    TaskDto toResponse(Task task);
}
