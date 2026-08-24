package com.foxconn.smtchangeover.exceptions.strategies;

import org.springframework.stereotype.Component;

@Component
public class DefaultExeptionStrategy implements ExceptionHandlerStrategy{
    @Override
    public boolean supports(Exception ex) {
        return true;
    }

    @Override
    public String handle(Exception ex) {
        return ex.getMessage();
    }
}