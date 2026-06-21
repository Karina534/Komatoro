package org.example.komatoro.exeption;

import org.springframework.http.HttpStatus;

public class EmailAlreadyInUseException extends BusinessException {
    public EmailAlreadyInUseException(String email) {
        super(
                "EMAIL_ALREADY_IN_USE",
                String.format("Email %s is already in use", email),
                HttpStatus.CONFLICT
        );
    }
}
