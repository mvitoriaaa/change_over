package com.foxconn.smtchangeover.exceptions;

public class WoNumberAlreadyExistsException extends ResourceAlreadyExistsException{
    public WoNumberAlreadyExistsException(String message) {
        super(message);
    }
}