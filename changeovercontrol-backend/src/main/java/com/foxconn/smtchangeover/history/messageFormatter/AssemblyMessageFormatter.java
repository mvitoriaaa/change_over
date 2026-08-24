package com.foxconn.smtchangeover.history.messageFormatter;

import com.foxconn.smtchangeover.model.Assembly;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@AllArgsConstructor
public class AssemblyMessageFormatter implements HistoryMessageFormatter {

    @Override
    public boolean supports(Class<?> clazz) {
        return Assembly.class.isAssignableFrom(clazz);
    }

    @Override
    public String format(
            String propertyName,
            Object oldValue,
            Object newValue
    ) {
        Assembly oldAssembly = (Assembly) oldValue;
        Assembly newAssembly = (Assembly) newValue;

        if (propertyName == null) {
            return "Assembly Criada";
        }

        if (propertyName.equals("status")) {
            return String.format(
                    "Status da Montagem Atualizado para %s",
                    newAssembly.getStatus().getDisplayName()
            );
        }

        if (propertyName.equals("materialReceivedPercentage")) {
            return String.format(
                    "Material Recebido Atualizado para %s%%",
                    newAssembly.getMaterialReceivedPercentage()
            );
        }

        if (propertyName.equals("startTime")) {
            return String.format(
                    "Montagem Iniciada por",
                    newAssembly.getStartedBy() != null ? newAssembly.getStartedBy() : "Sistema"
            );
        }

        if (propertyName.equals("endTime")) {
            String message = String.format(
                    "" +
                            "Montagem Finalizada"
                    ,
                    newAssembly.getFinishedBy() != null ? newAssembly.getFinishedBy() : "Sistema"
            );
            if (newAssembly.getJustification() != null && !newAssembly.getJustification().isEmpty()
                    && !newAssembly.getJustification().startsWith("RESET:")) {
                message += String.format(" - Justificativa: %s", newAssembly.getJustification());
            }
            return message;
        }

        if (propertyName.equals("justification") && newAssembly.getJustification() != null &&
                newAssembly.getJustification().startsWith("RESET:")) {
            return "Montagem Resetada por Manager";
        }

        if (propertyName.equals("standardCycleTime")) {
            return String.format(
                    "Tempo Padrão Atualizado para %s minutos",
                    newAssembly.getStandardCycleTime()
            );
        }

        if (propertyName.equals("startedBy")) {
            return String.format(
                    "Responsável pelo Início Atualizado",
                    newAssembly.getStartedBy()
            );
        }

        if (propertyName.equals("finishedBy")) {
            return String.format(
                    "Responsável pela Finalização Atualizado",
                    newAssembly.getFinishedBy()
            );
        }

        return "Alteração na Assembly";
    }
}