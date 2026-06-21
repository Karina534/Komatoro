package org.example.komatoro.exeption;

import org.springframework.http.HttpStatus;

public class WrongCredentials extends BusinessException{
    public WrongCredentials(String credential){
        super(
                "WRONG_CREDENTIALS",
                String.format( "Your %s is wrong", credential),
                HttpStatus.BAD_REQUEST
        );
    }
}
