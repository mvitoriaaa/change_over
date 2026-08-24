package com.foxconn.smtchangeover.exceptions;

public class PdfQueueFullException extends RuntimeException {
    public PdfQueueFullException(String message) {
        super(message);
    }
}
