package org.example.komatoro.exeption;

import org.springframework.http.HttpStatus;

public class S3Exception extends BusinessException{

    public S3Exception(String message){
        super(
                "SAVE_FAILED",
                message,
                HttpStatus.INTERNAL_SERVER_ERROR
        );
    }
}
