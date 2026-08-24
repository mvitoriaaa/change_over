package com.foxconn.smtchangeover.exceptions.strategies;

import com.foxconn.smtchangeover.exceptions.UploadFileException;
import org.springframework.stereotype.Component;

@Component
public class UploadFileExceptionStrategy implements ExceptionHandlerStrategy {

    @Override
    public boolean supports(Exception ex) {
        return ex instanceof UploadFileException;
    }

    @Override
    public String handle(Exception ex) {
        String message = ex.getMessage();
        return (message == null || message.isEmpty())
                ? "Erro no upload do arquivo"
                : message;
    }
}