package com.foxconn.smtchangeover.history.messageFormatter;

import com.foxconn.smtchangeover.model.Flow;
import org.springframework.stereotype.Component;

@Component
public class FlowMessageFormatter implements HistoryMessageFormatter {

    @Override
    public boolean supports(Class<?> clazz) {
        return Flow.class.isAssignableFrom(clazz);
    }

    @Override
    public String format(String propertyName, Object oldValue, Object newValue) {
        Flow oldFlow = (Flow) oldValue;
        Flow newFlow = (Flow) newValue;

        if (propertyName == null) {
            if (oldFlow == null) {
                return "Fluxo de aprovação criado";
            }
            if (newFlow == null) {
                return "Fluxo de aprovação removido";
            }
            return "Fluxo de aprovação atualizado";
        }

        return switch (propertyName) {
            case "title" -> String.format("Nome atualizado de '%s' para '%s'",
                    oldFlow != null ? oldFlow.getTitle() : "-",
                    newFlow != null ? newFlow.getTitle() : "-");
            case "sequential" -> {
                boolean isSequential = newFlow != null && Boolean.TRUE.equals(newFlow.getSequential());
                yield "Tipo atualizado para " + (isSequential ? "Sequencial" : "Paralelo");
            }
            case "enabled" -> {
                boolean enabled = newFlow != null && Boolean.TRUE.equals(newFlow.getEnabled());
                yield enabled ? "Fluxo de aprovação ativado" : "Fluxo de aprovação desativado";
            }
            case "useTo" -> String.format("Destino de uso atualizado para '%s'",
                    newFlow != null && newFlow.getUseTo() != null ? newFlow.getUseTo().name() : "-");
            default -> "Fluxo de aprovação atualizado";
        };
    }
}
