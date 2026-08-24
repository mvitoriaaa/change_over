package com.foxconn.smtchangeover.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.UNPROCESSABLE_ENTITY)
public class ProcessFileException extends RuntimeException {
    public ProcessFileException(String message) {
        super(message);
    }
    
    public ProcessFileException(String message, Throwable cause) {
        super(message, cause);
    }
}