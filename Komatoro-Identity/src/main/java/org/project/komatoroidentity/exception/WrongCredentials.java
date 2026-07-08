package org.project.komatoroidentity.exception;

import org.springframework.http.HttpStatus;

import java.util.Map;

public class WrongCredentials extends BusinessException{
    public WrongCredentials(String credential){
        super(
                "WRONG_CREDENTIALS",
                "credential.wrong",
                new Object[]{credential},
                Map.of(
                        "credential", credential
                ),
                HttpStatus.BAD_REQUEST
        );
    }
}
