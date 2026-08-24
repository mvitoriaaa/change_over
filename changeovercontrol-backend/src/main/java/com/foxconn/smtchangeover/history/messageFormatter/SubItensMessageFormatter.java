package com.foxconn.smtchangeover.history.messageFormatter;

import com.foxconn.smtchangeover.model.SubItens;
import org.springframework.stereotype.Component;

@Component
public class SubItensMessageFormatter implements HistoryMessageFormatter {

    @Override
    public boolean supports(Class<?> clazz) {
        return SubItens.class.isAssignableFrom(clazz);
    }

    @Override
    public String format(String propertyName, Object oldValue, Object newValue) {
        SubItens old = (SubItens) oldValue;
        SubItens current = (SubItens) newValue;

        if (propertyName == null && old == null) {
            return "Subitem adicionado";
        }

        if (propertyName == null && newValue == null) {
            return String.format("Subitem '%s' excluído", old.getDescription());
        }

        return String.format("Subitem '%s' atualizado", current != null ? current.getDescription() : "");
    }
}
