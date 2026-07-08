package org.project.komatoroproductivity.exception;

import org.springframework.http.HttpStatus;

import java.util.Map;

/**
 * Исключение, которое выбрасывается, если пользователь запустить вторую сессию
 */
public class RunningSessionAlreadyExistException extends BusinessException{
    public RunningSessionAlreadyExistException(Long sessionId, Long userId){
        super(
                "RUNNING_SESSION_ALREADY_EXIST",
                "session.running.exist",
                new Object[]{},
                Map.of("runningSessionId", sessionId,
                        "userId", userId),
                HttpStatus.CONFLICT
        );
    }

    public RunningSessionAlreadyExistException(Long userId){
        super(
                "RUNNING_SESSION_ALREADY_EXIST",
                "session.running.exist",
                new Object[]{},
                Map.of("userId", userId),
                HttpStatus.CONFLICT
        );
    }

    public RunningSessionAlreadyExistException(){
        super(
                "RUNNING_SESSION_ALREADY_EXIST",
                "session.running.exist"
        );
    }
}
