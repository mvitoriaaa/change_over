package com.foxconn.smtchangeover.history.messageFormatter;

import com.foxconn.smtchangeover.model.Wf;
import org.springframework.stereotype.Component;

@Component
public class WfHistoryMessageFormatter implements HistoryMessageFormatter {

    @Override
    public boolean supports(Class<?> clazz) {
        return Wf.class.isAssignableFrom(clazz);
    }

    @Override
    public String format(
            String propertyName,
            Object oldValue,
            Object newValue) {
        Wf oldWf = (Wf) oldValue;
        Wf newWf = (Wf) newValue;

        if (propertyName == null) {
            if (oldWf == null) {
                return String.format("W.F gerada versão %s",
                        newWf.getVersion());
            }

            return String.format(
                    "W.F atualizada versão %s",
                    newWf.getVersion());
        }
        if (propertyName.equals("status")) {
            String statusString;
            switch (newWf.getStatus()) {
                case CANCELLED-> statusString = "Cancelado";
                case IN_PROGRESS -> statusString = "Em Andamento";
                case COMPLETED -> statusString = "Concluído";
                default -> statusString = "Desconhecido";
            }

            return String.format("W.F status alterado para %s",
                    statusString);
        }


        return "W.F Desatualizada";
    }

}
