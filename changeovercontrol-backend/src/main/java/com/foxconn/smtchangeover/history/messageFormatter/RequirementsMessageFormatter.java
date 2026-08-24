package com.foxconn.smtchangeover.history.messageFormatter;

import com.foxconn.smtchangeover.model.Requirements;
import org.springframework.stereotype.Component;

@Component
public class RequirementsMessageFormatter implements HistoryMessageFormatter {

    @Override
    public boolean supports(Class<?> clazz) {
        return Requirements.class.isAssignableFrom(clazz);
    }

    @Override
    public String format(String propertyName, Object oldValue, Object newValue) {
        if (propertyName == null && oldValue == null) {
            return "Requisito adicionado entre atividades";
        }

        if (propertyName == null && newValue == null) {
            return "Requisito removido entre atividades";
        }

        return "Requisito entre atividades atualizado";
    }
}
