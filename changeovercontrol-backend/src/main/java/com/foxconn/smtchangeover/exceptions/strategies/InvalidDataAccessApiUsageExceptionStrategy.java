package com.foxconn.smtchangeover.exceptions.strategies;

import org.springframework.dao.InvalidDataAccessApiUsageException;
import org.springframework.stereotype.Component;

@Component
public class InvalidDataAccessApiUsageExceptionStrategy  implements ExceptionHandlerStrategy {
    @Override
    public boolean supports(Exception ex) {
        return ex instanceof InvalidDataAccessApiUsageException;
    }

    @Override
    public String handle(Exception ex) {
        return ex.getMessage();
    }
}
