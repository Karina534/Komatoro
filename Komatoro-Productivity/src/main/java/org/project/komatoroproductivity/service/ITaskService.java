package org.project.komatoroproductivity.service;

import org.project.komatoroproductivity.dto.request.task.CreateTask;
import org.project.komatoroproductivity.dto.request.task.UpdateTask;
import org.project.komatoroproductivity.dto.request.task.MoveTo;
import org.project.komatoroproductivity.dto.response.task.TaskDto;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public interface ITaskService {
    TaskDto create(UserDetails userDetails, CreateTask taskDTO);
    TaskDto update(UserDetails userDetails, Long taskId, UpdateTask taskDTO);
    void delete(UserDetails userDetails, Long taskId);
    TaskDto getById(UserDetails userDetails, Long taskId);
    List<TaskDto> getAllForUser(UserDetails userDetails);
    TaskDto activate(UserDetails userDetails, Long taskId);
    TaskDto complete(UserDetails userDetails, Long taskId);
    boolean isExist(Long taskId);
    boolean isActive(Long taskId);
    TaskDto moveToFolder(UserDetails userDetails, Long taskId, MoveTo moveTo);
}

