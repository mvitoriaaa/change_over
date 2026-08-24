package com.foxconn.smtchangeover.exceptions;

public class FirstAccessRequiredException extends RuntimeException {
    public FirstAccessRequiredException(String message) {
        super(message);
    }
}
