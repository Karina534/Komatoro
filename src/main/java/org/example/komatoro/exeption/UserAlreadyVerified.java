package org.example.komatoro.exeption;

import org.springframework.http.HttpStatus;

public class UserAlreadyVerified extends BusinessException{

    public UserAlreadyVerified(){
        super(
                "USER_VERIFIED",
                "user.already.verified",
                HttpStatus.BAD_REQUEST
        );
    }
}
