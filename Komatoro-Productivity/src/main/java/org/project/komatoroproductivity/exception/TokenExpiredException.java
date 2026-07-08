package org.project.komatoroproductivity.exception;

import org.springframework.http.HttpStatus;

public class TokenExpiredException extends BusinessException{

    public TokenExpiredException() {
        super(
                "TOKEN_EXPIRED",
                "token.expired",
                HttpStatus.BAD_REQUEST
        );
    }
}
