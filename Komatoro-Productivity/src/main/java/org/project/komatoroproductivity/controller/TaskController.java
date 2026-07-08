package org.project.komatoroproductivity.controller;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.extern.slf4j.Slf4j;
import org.project.komatoroproductivity.dto.request.task.CreateTask;
import org.project.komatoroproductivity.dto.request.task.UpdateTask;
import org.project.komatoroproductivity.dto.request.task.MoveTo;
import org.project.komatoroproductivity.dto.response.task.TaskDto;
import org.project.komatoroproductivity.service.ITaskService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@Validated
@RestController
@RequestMapping("/api/v1/tasks")
public class TaskController {
    private final ITaskService taskService;

    public TaskController(ITaskService taskService) {
        this.taskService = taskService;
    }

    @Operation(summary = "Create a new task for a user")
    @PostMapping
    public ResponseEntity<?> createTask(
            @Valid @RequestBody CreateTask createTaskDTO,
            @AuthenticationPrincipal UserDetails userDetails
            ){
        TaskDto created = taskService.create(userDetails, createTaskDTO);

        return ResponseEntity.status(HttpStatus.CREATED)
                .contentType(MediaType.APPLICATION_JSON)
                .body(created);
    }

    @GetMapping
    public ResponseEntity<?> getAllTasksByUser(
                @AuthenticationPrincipal UserDetails userDetails
    ){
        List<TaskDto> list = taskService.getAllForUser(userDetails);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(list);
    }

    @PutMapping("/{taskId}")
    public ResponseEntity<?> updateTask(
            @PathVariable("taskId") @NotNull Long taskId,
            @Valid @RequestBody UpdateTask updateTaskDTO,
            @AuthenticationPrincipal UserDetails userDetails
            ){
        TaskDto updated = taskService.update(userDetails, taskId, updateTaskDTO);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(updated);
    }

    @PatchMapping("/{taskId}/complete")
    public ResponseEntity<?> completeTask(
            @PathVariable("taskId") @NotNull Long taskId,
            @AuthenticationPrincipal UserDetails userDetails
    ){
        TaskDto updated = taskService.complete(userDetails, taskId);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(updated);
    }

    @PatchMapping("/{taskId}/activate")
    public ResponseEntity<?> activateTask(
            @PathVariable("taskId") @NotNull Long taskId,
            @AuthenticationPrincipal UserDetails userDetails
    ){
        TaskDto updated = taskService.activate(userDetails, taskId);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(updated);
    }

    @DeleteMapping("/{taskId}")
    public ResponseEntity<?> deleteTask(
            @PathVariable("taskId") @NotNull Long taskId,
            @AuthenticationPrincipal UserDetails userDetails
    ){
        taskService.delete(userDetails, taskId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{taskId}")
    public ResponseEntity<?> getTaskById(
            @PathVariable("taskId") @NotNull Long taskId,
            @AuthenticationPrincipal UserDetails userDetails
    ){
        TaskDto taskDto = taskService.getById(userDetails, taskId);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(taskDto);
    }

    @PatchMapping("/{taskId}/move")
    public ResponseEntity<?> moveToFolder(
            @PathVariable("taskId") @NotNull Long taskId,
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody MoveTo moveTo) {
        TaskDto updated = taskService.moveToFolder(userDetails, taskId, moveTo);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(updated);
    }
}

