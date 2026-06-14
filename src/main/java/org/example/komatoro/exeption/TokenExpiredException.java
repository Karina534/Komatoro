package org.example.komatoro.exeption;

import org.springframework.http.HttpStatus;

public class TokenExpiredException extends BusinessException{

    public TokenExpiredException() {
        super(
                "TOKEN_EXPIRED",
                "Your token is expired",
                HttpStatus.BAD_REQUEST
        );
    }
}
