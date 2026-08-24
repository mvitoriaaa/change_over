package com.foxconn.smtchangeover.history.messageFormatter;

import com.foxconn.smtchangeover.model.ResourceItems;
import org.springframework.stereotype.Component;

@Component
public class ResourceItemsMessageFormatter implements HistoryMessageFormatter {

    @Override
    public boolean supports(Class<?> clazz) {
        return ResourceItems.class.isAssignableFrom(clazz);
    }

    @Override
    public String format(String propertyName, Object oldValue, Object newValue) {
        ResourceItems old = (ResourceItems) oldValue;

        if (propertyName == null && old == null) {
            return "Recurso adicionado à atividade";
        }

        if (propertyName == null && newValue == null) {
            return "Recurso removido da atividade";
        }

        return "Recurso da atividade atualizado";
    }
}
