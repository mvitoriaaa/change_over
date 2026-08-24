package com.foxconn.smtchangeover.exceptions.strategies;

import com.fasterxml.jackson.core.JsonParseException;
import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import com.fasterxml.jackson.databind.exc.UnrecognizedPropertyException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.stereotype.Component;

import java.util.stream.Collectors;

@Component
public class HttpMessageNotReadableExceptionStrategy implements ExceptionHandlerStrategy {
    @Override
    public boolean supports(Exception ex) {
        return ex instanceof HttpMessageNotReadableException;
    }

    @Override
    public String handle(Exception ex) {
        Throwable rootCause = ex.getCause();

        // Caso 1: Campo desconhecido no JSON
        if (rootCause instanceof UnrecognizedPropertyException cause) {
            String unrecognizedField = cause.getPropertyName();

            return String.format(
                    "Invalid field in request body. The field '%s' is not recognized.",
                    unrecognizedField
            );
        }

        // Caso 2: Formato de valor inválido (ex: String em vez de número)
        if (rootCause instanceof InvalidFormatException cause) {
            String fieldName = cause.getPath().stream()
                    .map(ref -> ref.getFieldName())
                    .collect(Collectors.joining("."));
            String invalidValue = cause.getValue().toString();
            String expectedType = cause.getTargetType().getSimpleName();

            return String.format(
                    "Invalid format for field '%s'. The value '%s' is not a valid '%s'.",
                    fieldName, invalidValue, expectedType
            );
        }

        // Caso 3: Erro de sintaxe geral do JSON
        if (rootCause instanceof JsonParseException cause) {
            return "Invalid JSON format.";
        }

        // Caso genérico, se a causa raiz for outra
        return "Could not parse the request body. Please check the JSON format.";

    }
}