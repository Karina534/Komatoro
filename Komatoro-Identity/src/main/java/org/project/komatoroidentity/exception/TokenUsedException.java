package org.project.komatoroidentity.exception;

import org.springframework.http.HttpStatus;

public class TokenUsedException extends BusinessException{

    public TokenUsedException() {
        super(
                "TOKEN_USED",
                "token.used",
                HttpStatus.BAD_REQUEST
        );
    }
}
