package com.foxconn.smtchangeover.history.messageFormatter;

import com.foxconn.smtchangeover.model.WorkOrder;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@AllArgsConstructor
public class WorkOrderMessageFormatter implements HistoryMessageFormatter {

    @Override
    public boolean supports(Class<?> clazz) {
        return WorkOrder.class.isAssignableFrom(clazz);
    }

    @Override
    public String format(
            String propertyName,
            Object oldValue,
            Object newValue
    ) {
        WorkOrder oldWorkOrder = (WorkOrder) oldValue;
        WorkOrder newWorkOrder = (WorkOrder) newValue;


        if (propertyName == null) {
            return "W.O. criada";
        }

        if (propertyName.equals("bom")) {
            return String.format(
                    "BOM carregada %s",
                    newWorkOrder.getBom().getVersion()
            );
        }

        if (propertyName.equals("feederList")) {
            return String.format(
                    "Feeder List versão %s gerado",
                    newWorkOrder.getFeederList().getVersion()
            );
        }

        if (propertyName.equals("priority")) {
            Integer priority = newWorkOrder.getPriority();
            if (priority != null && priority == 0) {
                return "Prioridade atualizada para sem prioridade";
            }
            return String.format(
                    "Prioridade atualizada para %s",
                    priority
            );

        }

        if (propertyName.equals("status")) {
            String statusString;
                    switch (newWorkOrder.getStatus()) {
                        case CANCELLED-> statusString = "Cancelado";
                        case IN_PROGRESS -> statusString = "Em Andamento";
                        case COMPLETED -> statusString = "Concluído";
                        default -> statusString = "Desconhecido";
                    }

            return String.format("WO status alterado para %s",
                    statusString);
        }



        return "Alteração na WorkOrder";
    }
}