package org.project.komatoroproductivity.exception;

import org.springframework.http.HttpStatus;

import java.util.Map;

public class TaskIsCompletedException extends BusinessException{
    public TaskIsCompletedException(Long taskId){
        super(
                "TASK_IS_COMPLETED",
                "task.completed",
                new Object[]{},
                Map.of("taskId", taskId),
                HttpStatus.BAD_REQUEST
        );
    }
}
