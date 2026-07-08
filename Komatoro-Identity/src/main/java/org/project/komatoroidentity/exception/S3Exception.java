package org.project.komatoroidentity.exception;

import org.springframework.http.HttpStatus;

public class S3Exception extends BusinessException{

    public S3Exception(String messageKey){
        super(
                "SAVE_FAILED",
                messageKey,
                HttpStatus.INTERNAL_SERVER_ERROR
        );
    }
}
