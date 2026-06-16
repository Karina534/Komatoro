package org.example.komatoro.exeption;

import org.springframework.http.HttpStatus;

public class UnsupportedFileType extends BusinessException{

    public UnsupportedFileType(){
        super(
                "UNSUPPORTED_FILE_TYPE",
                "Ваш формат файлов не поддерживается",
                HttpStatus.BAD_REQUEST
        );
    }
}
