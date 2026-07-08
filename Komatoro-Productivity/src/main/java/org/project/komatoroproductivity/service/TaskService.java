package org.project.komatoroproductivity.service;

import lombok.extern.slf4j.Slf4j;
import org.project.komatoroproductivity.dto.request.task.CreateTask;
import org.project.komatoroproductivity.dto.request.task.UpdateTask;
import org.project.komatoroproductivity.dto.request.task.MoveTo;
import org.project.komatoroproductivity.dto.response.task.TaskDto;
import org.project.komatoroproductivity.exception.FolderTaskLimitExceededException;
import org.project.komatoroproductivity.exception.NotFoundException;
import org.project.komatoroproductivity.exception.OwningDeniedException;
import org.project.komatoroproductivity.mapper.TaskMapper;
import org.project.komatoroproductivity.model.Folder;
import org.project.komatoroproductivity.model.Task;
import org.project.komatoroproductivity.model.User;
import org.project.komatoroproductivity.repository.IFolderRepo;
import org.project.komatoroproductivity.repository.ITaskRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

@Slf4j
@Transactional
@Service
public class TaskService implements ITaskService{
    private final ITaskRepository taskRepository;
    private final IFolderRepo folderRepo;
    private final TaskMapper taskMapper;
    private final IUserService userService;

    public TaskService(ITaskRepository taskRepository, IFolderRepo folderRepo, TaskMapper taskMapper, IUserService userService) {
        this.taskRepository = taskRepository;
        this.folderRepo = folderRepo;
        this.taskMapper = taskMapper;
        this.userService = userService;
    }

    @Override
    public TaskDto create(UserDetails userDetails, CreateTask taskDTO) {
        User user = userService.getUserFromUserDetails(userDetails);

        Task task = taskMapper.dtoToEntity(taskDTO);
        task.setUser(user);
        applyFolderIfProvided(task, taskDTO.folderId(), user);

        Task savedTask = taskRepository.save(task);
        return taskMapper.toResponse(savedTask);
    }

    @Override
    public TaskDto update(UserDetails userDetails, Long taskId, UpdateTask taskDTO) {
        User user = userService.getUserFromUserDetails(userDetails);
        Task task = getOwnedTask(taskId, user);

        taskMapper.updateEntityFromDto(taskDTO, task);

        Task updatedTask = taskRepository.save(task);
        return taskMapper.toResponse(updatedTask);
    }

    @Override
    public TaskDto complete(UserDetails userDetails, Long taskId){
        User user = userService.getUserFromUserDetails(userDetails);
        Task task = getOwnedTask(taskId, user);

        task.setActive(false);
        task.setCompletedAt(Instant.now());

        Task updatedTask = taskRepository.save(task);
        return taskMapper.toResponse(updatedTask);
    }

    @Override
    public TaskDto activate(UserDetails userDetails, Long taskId){
        User user = userService.getUserFromUserDetails(userDetails);
        Task task = getOwnedTask(taskId, user);

        task.setActive(true);
        task.setCompletedAt(null);

        Task updatedTask = taskRepository.save(task);
        return taskMapper.toResponse(updatedTask);
    }

    @Override
    public void delete(UserDetails userDetails, Long taskId) {
        User user = userService.getUserFromUserDetails(userDetails);
        Task task = getOwnedTask(taskId, user);
        taskRepository.delete(task);
    }

    @Transactional(readOnly = true)
    @Override
    public TaskDto getById(UserDetails userDetails, Long taskId) {
        User user = userService.getUserFromUserDetails(userDetails);
        Task task = getOwnedTask(taskId, user);
        return taskMapper.toResponse(task);
    }

    @Transactional(readOnly = true)
    @Override
    public List<TaskDto> getAllForUser(UserDetails userDetails) {
        User user = userService.getUserFromUserDetails(userDetails);
        return taskRepository.findByUser_Id(user.getId()).stream().map(taskMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    @Override
    public boolean isExist(Long taskId){
        return taskRepository.existsById(taskId);
    }

    @Override
    public boolean isActive(Long taskId) {
        return taskRepository.findById(taskId)
                .orElseThrow(() -> new NotFoundException(taskId, Task.class))
                .isActive();
    }

    @Override
    public TaskDto moveToFolder(UserDetails userDetails, Long taskId, MoveTo moveTo) {
        User user = userService.getUserFromUserDetails(userDetails);
        Task task = getOwnedTask(taskId, user);

        if (moveTo == null || moveTo.folderId() == null) {
            task.setFolder(null);
            return taskMapper.toResponse(taskRepository.save(task));
        }

        Folder folder = getOwnedFolder(moveTo.folderId(), user);
        ensureFolderHasCapacity(folder, task);

        task.setFolder(folder);
        Task updatedTask = taskRepository.save(task);
        return taskMapper.toResponse(updatedTask);
    }

    private Task getOwnedTask(Long taskId, User user) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new NotFoundException(taskId, Task.class));

        if (!task.getUser().equals(user)) {
            throw new OwningDeniedException();
        }

        return task;
    }

    private Folder getOwnedFolder(Long folderId, User user) {
        Folder folder = folderRepo.findById(folderId)
                .orElseThrow(() -> new NotFoundException(folderId, Folder.class));

        if (!folder.getUser().equals(user)) {
            throw new OwningDeniedException();
        }

        return folder;
    }

    private void applyFolderIfProvided(Task task, Long folderId, User user) {
        if (folderId == null) {
            return;
        }

        Folder folder = getOwnedFolder(folderId, user);
        ensureFolderHasCapacity(folder, task);
        task.setFolder(folder);
    }

    private void ensureFolderHasCapacity(Folder folder, Task task) {
        Long currentFolderId = task.getFolder() == null ? null : task.getFolder().getId();
        if (Objects.equals(currentFolderId, folder.getId())) {
            return;
        }

        long folderTaskCount = taskRepository.countByFolder_Id(folder.getId());
        if (folderTaskCount >= folder.getTaskLimit()) {
            throw new FolderTaskLimitExceededException(folder.getId(), folder.getTaskLimit());
        }
    }
}
