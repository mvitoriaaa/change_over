package com.foxconn.smtchangeover.exceptions;

import org.springframework.http.HttpStatus;

public class ApiAuthenticationException extends RuntimeException {

    private final HttpStatus status;

    public ApiAuthenticationException(String message) {
        super(message);
        this.status = HttpStatus.UNAUTHORIZED;
    }

    public ApiAuthenticationException(String message, HttpStatus status) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}