package com.foxconn.smtchangeover.history.messageFormatter;

import com.foxconn.smtchangeover.model.ChecklistItens;
import org.springframework.stereotype.Component;

@Component
public class ChecklistItensMessageFormatter implements HistoryMessageFormatter {
    @Override
    public boolean supports(Class<?> clazz) {
        return ChecklistItens.class.isAssignableFrom(clazz);
    }

    @Override
    public String format(
            String propertyName,
            Object oldValue,
            Object newValue
    ) {
        ChecklistItens oldChecklistItens = (ChecklistItens) oldValue;
        ChecklistItens newChecklistItens = (ChecklistItens) newValue;

        if (propertyName == null && oldChecklistItens == null) {
            return "Atividade adicionada";
        }

        if (propertyName == null && newValue == null) {
            return String.format("Atividade %s excluída", oldChecklistItens.getDescription());
        }

        if (propertyName.equals("activityTime")) {
            return String.format("Tempo da atividade %s atualizado", newChecklistItens.getDescription());
        }

        return String.format("Atividade %s atualizada", newChecklistItens.getDescription());
    }
}