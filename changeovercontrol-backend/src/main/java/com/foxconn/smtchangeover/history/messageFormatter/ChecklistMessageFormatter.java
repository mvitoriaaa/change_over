package com.foxconn.smtchangeover.history.messageFormatter;

import com.foxconn.smtchangeover.model.Checklist;
import org.springframework.stereotype.Component;

@Component
public class ChecklistMessageFormatter implements HistoryMessageFormatter {

    @Override
    public boolean supports(Class<?> clazz) {
        return Checklist.class.isAssignableFrom(clazz);
    }

    @Override
    public String format(
            String propertyName,
            Object oldValue,
            Object newValue
    ) {
        Checklist oldChecklist = (Checklist) oldValue;
        Checklist newChecklist = (Checklist) newValue;

        if (propertyName == null && oldChecklist == null) {
            return "Checklist criado";
        }

        if (propertyName.equals("status")) {
            return String.format("Status atualizado para %s", newChecklist.getStatus());
        }

        if (propertyName.equals("totalTime")) {
            return "Tempo total atualizado";
        }

        if (propertyName.equals("flow")) {
            return "Fluxo de aprovação adicionado";
        }

        return "Checklist atualizado";
    }
}