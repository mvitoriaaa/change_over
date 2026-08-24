package com.foxconn.smtchangeover.history.messageFormatter;

import org.springframework.stereotype.Component;

@Component
public class DefaultHistoryMessageFormatter implements HistoryMessageFormatter {

    @Override
    public boolean supports(Class<?> clazz) {
        return true;
    }

    @Override
    public String format(
            String propertyName,
            Object oldValue,
            Object newValue
    ) {
        // A lógica de formatação genérica que já tínhamos
        String oldValueStr = oldValue != null ? oldValue.toString() : "null";
        String newValueStr = newValue != null ? newValue.toString() : "null";

        if (oldValue == null && newValue != null) {
            return "Criado";
        }

        return String.format("Alterado de '%s' para '%s'", oldValueStr, newValueStr);
    }
}