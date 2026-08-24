package com.foxconn.smtchangeover.exceptions.strategies;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.stream.Collectors;

@Slf4j
@Component
public class ConstraintViolationExceptionStrategy implements ExceptionHandlerStrategy {
    @Override
    public boolean supports(Exception ex) {
        return ex instanceof ConstraintViolationException;
    }

    @Override
    public String handle(Exception ex) {
        if (ex instanceof ConstraintViolationException constraintEx) {
            if (!constraintEx.getConstraintViolations().isEmpty()) {
                return constraintEx.getConstraintViolations()
                    .stream()
                    .map(ConstraintViolation::getMessage)
                    .collect(Collectors.joining("; "));
            }
        }
        return "Validation constraint violation occurred";
    }
}