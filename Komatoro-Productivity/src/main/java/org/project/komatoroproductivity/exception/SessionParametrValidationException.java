package org.project.komatoroproductivity.exception;

import org.springframework.http.HttpStatus;

import java.util.Map;

/**
 * Исключение, если пользователь пытается установить значение, которое противоречит ограничению на поле сессии
 */
public class SessionParametrValidationException extends BusinessException {
    public SessionParametrValidationException(String param){
        super(
                "INVALID_SESSION_PARAMETER",
                "session.invalid_parameter",
                new Object[]{param},
                Map.of("param", param),
                HttpStatus.UNPROCESSABLE_ENTITY
        );
    }
}
