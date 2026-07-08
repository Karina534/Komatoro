package org.project.komatoroproductivity.exception;

import org.project.komatoroproductivity.model.TomatoStatus;
import org.springframework.http.HttpStatus;

import java.util.Map;

/**
 * Исключение, если пользователь пытается изменить статус сессии на недопустимый
 */
public class InvalidSessionStatusException extends BusinessException{
    public InvalidSessionStatusException(TomatoStatus status){
        super(
                "INVALID_SESSION_STATUS",
                "session.unsupported_status",
                new Object[]{status},
                HttpStatus.CONFLICT
        );
    }

    public InvalidSessionStatusException(Long sessionId, TomatoStatus status){
        super(
                "INVALID_SESSION_STATUS",
                "session.unsupported_status",
                new Object[]{status},
                Map.of("sessionId", sessionId,
                        "putStatus", status),
                HttpStatus.CONFLICT
        );
    }
}

