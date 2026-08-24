package com.foxconn.smtchangeover.exceptions.strategies;

import org.springframework.stereotype.Component;

@Component
public class IllegalArgumentExceptionStrategy implements ExceptionHandlerStrategy {

    @Override
    public boolean supports(Exception ex) {
        return ex instanceof IllegalArgumentException;
    }

    @Override
    public String handle(Exception ex) {
        return ex.getMessage();
    }
}
