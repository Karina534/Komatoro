package org.project.komatoroidentity.exception;

import jakarta.servlet.http.HttpServletRequest;
import lombok.Getter;
import org.springframework.http.HttpStatus;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Абстрактный класс для всех бизнес исключений
 */
@Getter
public abstract class BusinessException extends RuntimeException{
    private final String code;
    private final String messageKey;
    private final Object[] messageArgs;
    private final Instant timestamp;
    private final Map<String, Object> details;
    private final HttpStatus httpStatus;

    public BusinessException(
            String code,
            String messageKey,
            Object[] messageArgs,
            Map<String, Object> details,
            HttpStatus httpStatus) {
        super(messageKey);
        this.code = code;
        this.messageKey = messageKey;
        this.timestamp = Instant.now();
        this.messageArgs = messageArgs != null ? messageArgs : new Object[0];
        this.details = details != null ? details: Map.of();
        this.httpStatus = httpStatus != null ? httpStatus: HttpStatus.INTERNAL_SERVER_ERROR;
    }

    protected BusinessException(String code, String messageKey) {
        this(code, messageKey, new Object[0], Map.of(), HttpStatus.BAD_REQUEST);
    }

    protected BusinessException(String code, String messageKey, HttpStatus httpStatus){
        this(code, messageKey, new Object[0], Map.of(), httpStatus);
    }

    protected BusinessException(String code, String messageKey, Object[] messageArgs, HttpStatus httpStatus){
        this(code, messageKey, messageArgs, Map.of(), httpStatus);
    }

    /**
     * Преобразование исключения в ErrorResponse для отправки клиенту
     */
    public ErrorResponse toErrorResponse(HttpServletRequest request, String message){
        return ErrorResponse.builder()
                .errorId(generateErrorId())
                .timestamp(this.timestamp)
                .code(this.code)
                .message(message)
                .path(request.getRequestURI())
                .method(request.getMethod())
                .details(this.details)
                .build();
    }

    private String generateErrorId(){
        return "errId-" + UUID.randomUUID();
    }
}
