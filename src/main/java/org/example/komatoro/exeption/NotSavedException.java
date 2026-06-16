package org.example.komatoro.exeption;

import org.springframework.http.HttpStatus;

public class NotSavedException extends BusinessException{

    public NotSavedException(String message){
        super(
                "SAVE_FAILED",
                message,
                HttpStatus.INTERNAL_SERVER_ERROR
        );
    }
}
