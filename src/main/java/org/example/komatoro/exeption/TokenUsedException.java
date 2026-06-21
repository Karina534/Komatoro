package org.example.komatoro.exeption;

import org.springframework.http.HttpStatus;

public class TokenUsedException extends BusinessException{

    public TokenUsedException() {
        super(
                "TOKEN_USED",
                "The token has already been used, your email is verified.",
                HttpStatus.BAD_REQUEST
        );
    }
}
