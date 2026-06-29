package org.example.komatoro.exeption;

import org.springframework.http.HttpStatus;

public class OwningDeniedException extends BusinessException{
    public OwningDeniedException(){
        super(
                "FORBIDDEN_RESOURCE",
                "forbidden",
                HttpStatus.FORBIDDEN
        );
    }
}
