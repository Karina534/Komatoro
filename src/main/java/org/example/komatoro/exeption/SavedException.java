package org.example.komatoro.exeption;

import org.springframework.http.HttpStatus;

public class SavedException extends BusinessException{

    public SavedException(String message){
        super(
                "SAVE_FAILED",
                message,
                HttpStatus.INTERNAL_SERVER_ERROR
        );
    }
}
