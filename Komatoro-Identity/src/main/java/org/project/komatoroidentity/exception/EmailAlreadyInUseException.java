package org.project.komatoroidentity.exception;

import org.springframework.http.HttpStatus;

public class EmailAlreadyInUseException extends BusinessException {
    public EmailAlreadyInUseException(String email) {
        super(
                "EMAIL_ALREADY_IN_USE",
                "email.user.inuse",
                new Object[]{email},
                HttpStatus.CONFLICT
        );
    }
}
