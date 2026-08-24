package com.foxconn.smtchangeover.history.messageFormatter;

import com.foxconn.smtchangeover.model.TrItem;
import org.springframework.stereotype.Component;

@Component
public class TrItemHistoryMessageFormatter implements HistoryMessageFormatter {
    @Override
    public boolean supports(Class<?> clazz) {
        return TrItem.class.isAssignableFrom(clazz);
    }

    @Override
    public String format(
            String propertyName,
            Object oldValue,
            Object newValue
    ) {
        TrItem oldTrItem = (TrItem) oldValue;
        TrItem newTrItem = (TrItem) newValue;

        if (propertyName == null) {
            return String.format(
                    "Tr carregado, número %s",
                    newTrItem.getTrNumber()
            );
        }

        if (propertyName.equals("deliveryPercentage")) {
            return String.format(
                    "%s%% da separação entregue",
                    newTrItem.getDeliveryPercentage()
            );
        }

        if (propertyName.equals("percentageSeparation")) {
            return String.format(
                    "%s%% do material separado",
                    newTrItem.getPercentageSeparation()
            );
        }

        if (propertyName.equals("status")) {
            return newTrItem.getStatus().getFilterKey();
        }

        if (propertyName.equals("justification")) {
            return "Entrega realizada";
        }

        if (propertyName.equals("wf")) {
            return "Wf Atualizado";
        }

        return "Alteração no Tr";
    }
}
