package org.project.komatoroidentity.exception;

import jakarta.persistence.OptimisticLockException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSource;
import org.springframework.core.env.Environment;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.MailException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.Instant;
import java.util.*;

/**
 * Глобальный обработчик исключений REST API
 *
 * Этот класс перехватывает исключения, возникающие в контроллерах, и преобразует их в стандартизированные
 * HTTP-ответы с соответствующими кодами состояния и телами ошибок
 *
 * Основные функции:
 * Обработка бизнес-исключений ({@link BusinessException})
 * Валидация входных данных ({@link MethodArgumentNotValidException})
 * Обработка HTTP 404 ошибок ({@link NoResourceFoundException})
 * Обработка ошибок входных path параметров ({@link MethodArgumentTypeMismatchException})
 * Обработка ошибок безопасности ({@link AccessDeniedException})
 * Обработка ошибок оптимистичной блокировки ({@link OptimisticLockException}, {@link ObjectOptimisticLockingFailureException})
 * Обработка ошибок отправки почты ({@link MailException})
 * Обработка непредвиденных исключений
 */

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {
    private final Environment environment;
    private final MessageSource messageSource;

    public GlobalExceptionHandler(Environment environment, MessageSource messageSource) {
        this.environment = environment;
        this.messageSource = messageSource;
    }

    // Обработка кастомных бизнес исключений
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponse> handleBusinessException(
            BusinessException ex,
            HttpServletRequest request,
            Locale locale){
        log.warn("Business exception: code={}, path={}", ex.getCode(), request.getRequestURI(), ex);

        String message = messageSource.getMessage(
                ex.getMessageKey(),
                ex.getMessageArgs(),
                "An error occurred",
                locale
        );

        ErrorResponse errorResponse = ex.toErrorResponse(request, message);

        return ResponseEntity.status(ex.getHttpStatus()).body(errorResponse);
    }

    // Обработка валидации Spring Validation
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleArgumentValidationException(
            MethodArgumentNotValidException ex,
            HttpServletRequest request,
            Locale locale){
        Map<String, Object> response = new LinkedHashMap<>();

        response.put("timestamp", Instant.now());
        response.put("path", request.getRequestURI());
        response.put("status", HttpStatus.BAD_REQUEST.value());
        response.put("error",
                messageSource.getMessage(
                        "validation.failed",
                        null,
                        "Validation failed",
                        locale));

        Map<String, String> errors = new HashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(error ->
                errors.put(error.getField(), messageSource.getMessage(error, locale)));

        response.put("errors", errors);

        return ResponseEntity.badRequest().body(response);
    }

    // 404 - маршрут не найден
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(
            NoResourceFoundException ex,
            HttpServletRequest request,
            Locale locale){

        ErrorResponse errorResponse = ErrorResponse.builder()
                .code("ENDPOINT_NOT_FOUND")
                .message(messageSource.getMessage(
                        "error.endpoint.not_found",
                        null,
                        "Endpoint not found",
                        locale))
                .path(request.getRequestURI())
                .build();
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(errorResponse);
    }

    // Ошибки path variable конвертации
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleMethodArgumentTypeMismatch(
            MethodArgumentTypeMismatchException ex,
            HttpServletRequest request,
            Locale locale
    ){
        String message = messageSource.getMessage(
                "parameter.invalid",
                new Object[]{ex.getName(), ex.getValue()},
                String.format("Parameter '%s' has invalid value: %s", ex.getName(), ex.getValue()),
                locale
        );

        ErrorResponse errorResponse = ErrorResponse.builder()
                .code("INVALID_PARAMETER")
                .message(message)
                .path(request.getRequestURI())
                .details(Map.of(
                        "parameter", ex.getName(),
                        "value", ex.getValue()
                ))
                .build();

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .contentType(MediaType.APPLICATION_JSON)
                .body(errorResponse);
    }

    // Ошибки Spring Security
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDeniedException(
            AccessDeniedException ex,
            HttpServletRequest request,
            Locale locale){

        ErrorResponse errorResponse = ErrorResponse.builder()
                .errorId(UUID.randomUUID().toString())
                .timestamp(Instant.now())
                .code("ACCESS_DENIED")
                .message(messageSource.getMessage(
                        "access.denied",
                        null,
                        "Access denied",
                        locale))
                .path(request.getRequestURI())
                .method(request.getMethod())
                .details(Map.of(
                        "exception", ex.getClass().getSimpleName()
                ))
                .build();

        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(errorResponse);
    }

    // Обработка всех непредвиденных исключений
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpectedException(
            Exception ex,
            HttpServletRequest request,
            Locale locale){

        String activeProfile = environment.getProperty("spring.profiles.active", "default");
        boolean isDev = "dev".equals(activeProfile);
        log.error("Unexpected exception at path {}: ", request.getRequestURI(), ex);

        return ResponseEntity.internalServerError().body(ErrorResponse.builder()
                        .code("INTERNAL_SERVER_ERROR")
                .message(isDev ? ex.getMessage(): messageSource.getMessage(
                                "error.internal.server",
                                null,
                                "An unexpected error occurred, please try again later.",
                                locale))
                .build());
    }

    // Обработка ошибок оптимистичной блокировки (для двух одновременных запросов к сессии томатов)
    @ExceptionHandler(OptimisticLockException.class)
    public ResponseEntity<ErrorResponse> handleOptimisticLockException(
            OptimisticLockException ex,
            HttpServletRequest request,
            Locale locale){

        String activeProfile = environment.getProperty("spring.profiles.active", "default");
        boolean isDev = "dev".equals(activeProfile);
        log.warn("Optimistic lock exception by path: {}", request.getRequestURI(), ex);

        ErrorResponse errorResponse = ErrorResponse.builder()
                .code("CONCURRENT_MODIFICATION")
                .message(isDev ? ex.getMessage() : messageSource.getMessage(
                        "error.concurrent.modification",
                        null,
                        "The resource change failed, please repeat later.",
                        locale
                        ))
                .path(request.getRequestURI())
                .timestamp(Instant.now())
                .build();

        return ResponseEntity.status(HttpStatus.CONFLICT).body(errorResponse);
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ResponseEntity<ErrorResponse> handleObjectOptimisticLockingFailureException(
            ObjectOptimisticLockingFailureException ex,
            HttpServletRequest request,
            Locale locale){

        String activeProfile = environment.getProperty("spring.profiles.active", "default");
        boolean isDev = "dev".equals(activeProfile);
        log.warn("Optimistic lock exception by path: {}", request.getRequestURI(), ex);

        ErrorResponse errorResponse = ErrorResponse.builder()
                .code("CONCURRENT_MODIFICATION")
                .message(isDev ? ex.getMessage() : messageSource.getMessage(
                        "error.concurrent.modification",
                        null,
                        "The resource change failed, please repeat later.",
                        locale
                ))
                .path(request.getRequestURI())
                .timestamp(Instant.now())
                .build();

        return ResponseEntity.status(HttpStatus.CONFLICT).body(errorResponse);
    }

    // Обработка ошибок при отправке сообщений на почту
    @ExceptionHandler(MailException.class)
    public ResponseEntity<ErrorResponse> handleMailException(
            MailException ex,
            HttpServletRequest request,
            Locale locale){
        log.error("Mail sending error at path {}: ", request.getRequestURI(), ex);

        ErrorResponse errorResponse = ErrorResponse.builder()
                .code("MAIL_SENDING_ERROR")
                .message(messageSource.getMessage(
                        "error.mail.sending",
                        null,
                        "Failed to send email, please try again later.",
                        locale))
                .path(request.getRequestURI())
                .timestamp(Instant.now())
                .build();

        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(errorResponse);
    }
}
