package com.foxconn.smtchangeover.exceptions.strategies;

import org.springframework.stereotype.Component;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

@Component
public class MissingServletRequestPartExceptionStrategy implements ExceptionHandlerStrategy {

    @Override
    public boolean supports(Exception ex) {
        return ex instanceof MissingServletRequestPartException;
    }

    @Override
    public String handle(Exception ex) {
        MissingServletRequestPartException specificException = (MissingServletRequestPartException) ex;

        String missingPartName = specificException.getRequestPartName();

        String errorDetails = String.format(
                "'%s': is a required part and was not found in the request",
                missingPartName
        );

        return String.format(
                "Missing request part. { %s }",
                errorDetails
        );
    }
}