package com.foxconn.smtchangeover.exceptions.strategies;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.stereotype.Component;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Component
public class MethodArgumentNotValidExceptionStrategy implements ExceptionHandlerStrategy {
    @Override
    public boolean supports(Exception ex) {
        return ex instanceof MethodArgumentNotValidException;
    }

    @Override
    public String handle(Exception ex) {
        MethodArgumentNotValidException validationEx = (MethodArgumentNotValidException) ex;

        List<FieldError> fieldErrors = validationEx.getBindingResult().getFieldErrors();
        Class<?> dtoClass = Objects.requireNonNull(validationEx.getBindingResult().getTarget()).getClass();

        return fieldErrors
                .stream()
                .map(error -> {
                    String javaFieldName = error.getField();
                    String jsonFieldName = getJsonPropertyName(dtoClass, javaFieldName);
                    return String.format("%s: %s", jsonFieldName, error.getDefaultMessage());
                })
                .collect(Collectors.joining(
                        " | ",
                        "Validation error. Check the submitted fields { ",
                        " }"
                ));
    }

    private String getJsonPropertyName(Class<?> clazz, String javaFieldName) {
        try {
            Field field = clazz.getDeclaredField(javaFieldName);
            JsonProperty jsonProperty = field.getAnnotation(JsonProperty.class);
            if (jsonProperty != null && !jsonProperty.value().isEmpty()) {
                return jsonProperty.value();
            }
        } catch (NoSuchFieldException e) {
            return javaFieldName;
        }
        return javaFieldName;
    }
}