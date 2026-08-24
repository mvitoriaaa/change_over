package com.foxconn.smtchangeover.exceptions.strategies;

import org.springframework.stereotype.Component;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@Component
public class MethodArgumentMismatchExceptionStrategy implements ExceptionHandlerStrategy {

    @Override
    public boolean supports(Exception ex) {
        return ex instanceof MethodArgumentTypeMismatchException;
    }

    @Override
    public String handle(Exception ex) {
        MethodArgumentTypeMismatchException mismatchEx = (MethodArgumentTypeMismatchException) ex;

        String name = mismatchEx.getName();
        String requiredType = mismatchEx.getRequiredType().getSimpleName();
        Object value = mismatchEx.getValue();

        return String.format("O parâmetro '%s' com valor '%s' não é um formato válido. O formato esperado é '%s'.", name, value, requiredType);
    }
}