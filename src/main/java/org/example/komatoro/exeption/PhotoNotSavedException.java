package org.example.komatoro.exeption;

import org.springframework.http.HttpStatus;

public class PhotoNotSavedException extends BusinessException{

    public PhotoNotSavedException(){
        super(
                "FILE_NOT_SAVED",
                "Sorry, we couldn't save your image, try later",
                HttpStatus.SERVICE_UNAVAILABLE
        );
    }
}
