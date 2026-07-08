package org.project.komatoroidentity.exception;

import org.springframework.http.HttpStatus;

public class UnsupportedFileType extends BusinessException{

    public UnsupportedFileType(){
        super(
                "UNSUPPORTED_FILE_TYPE",
                "file.unsupported.type",
                HttpStatus.BAD_REQUEST
        );
    }
}
