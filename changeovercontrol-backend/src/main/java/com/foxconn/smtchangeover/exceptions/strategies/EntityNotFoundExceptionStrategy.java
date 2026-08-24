package com.foxconn.smtchangeover.exceptions.strategies;

import com.foxconn.smtchangeover.exceptions.EntityNotFoundException;
import org.springframework.stereotype.Component;

@Component
public class EntityNotFoundExceptionStrategy implements ExceptionHandlerStrategy {
    @Override
    public boolean supports(Exception ex) {
        return ex instanceof EntityNotFoundException;
    }

    @Override
    public String handle(Exception ex) {
        return ex.getMessage().isEmpty() ? "Entity not found." : ex.getMessage();
    }
}