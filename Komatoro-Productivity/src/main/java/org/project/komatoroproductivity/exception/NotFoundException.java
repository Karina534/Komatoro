package org.project.komatoroproductivity.exception;

import org.springframework.http.HttpStatus;

import java.time.LocalDate;
import java.util.Map;

/**
 * Исключение, которое выбрасывается, если объект в базе данных не была найдена по id, какой-то строке
 */
public class NotFoundException extends BusinessException{

    public NotFoundException(Long id, Class<?> clazz) {
        super(
                "NOT_FOUND",
                "not.found",
                new Object[]{id, clazz.getSimpleName()},
                Map.of("id", id,
                        "class", clazz),
                HttpStatus.NOT_FOUND
        );
    }

    public NotFoundException(String detail, Class<?> clazz){
        super(
                "NOT_FOUND_BY_DETAIL",
                "not.found.by.detail",
                new Object[]{clazz.getSimpleName(), detail},
                Map.of("detail", detail,
                        "class", clazz),
                HttpStatus.NOT_FOUND
        );
    }

    public NotFoundException(Long id, LocalDate date, Class<?> clazz){
        super(
                "NOT_FOUND",
                "not.found.by.detail",
                new Object[]{id, clazz.getSimpleName()},
                Map.of("detail", id,
                        "date", date,
                        "class", clazz),
                HttpStatus.NOT_FOUND
        );
    }
}
