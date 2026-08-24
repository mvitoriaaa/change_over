package com.foxconn.smtchangeover.exceptions;

public class InvalidWorkOrderStateException extends RuntimeException {
    public InvalidWorkOrderStateException(String message) {
        super(message);
    }
}