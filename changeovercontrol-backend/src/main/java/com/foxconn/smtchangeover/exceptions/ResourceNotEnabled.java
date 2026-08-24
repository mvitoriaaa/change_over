package com.foxconn.smtchangeover.exceptions;

public class ResourceNotEnabled extends RuntimeException {
    public ResourceNotEnabled(String message) {
        super(message);
    }
}