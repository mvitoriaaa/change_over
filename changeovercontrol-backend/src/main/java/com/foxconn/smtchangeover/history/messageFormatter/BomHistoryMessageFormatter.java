package com.foxconn.smtchangeover.history.messageFormatter;

import com.foxconn.smtchangeover.model.Bom;
import org.springframework.stereotype.Component;

@Component
public class BomHistoryMessageFormatter implements HistoryMessageFormatter {

    @Override
    public boolean supports(Class<?> clazz) {
        return Bom.class.isAssignableFrom(clazz);
    }

    @Override
    public String format(
            String propertyName,
            Object oldValue,
            Object newValue
    ) {
        Bom oldBom = (Bom) oldValue;
        Bom newBom = (Bom) newValue;

        if (propertyName == null) {
            if (oldBom == null) {
                return String.format(
                        "BOM carregada %s",
                        newBom.getVersion().toLowerCase()
                );
            }

            return String.format(
                    "BOM atualizada para %s",
                    newBom.getVersion().toLowerCase()
            );
        }

        if (propertyName.equals("workOrders")) {
            return String.format("Work Criada com B.O.M. %s",
                    newBom.getVersion().toLowerCase()
            );
        }

        if (propertyName.equals("feederLists")) {
            return String.format("Feeder List Criado com B.O.M. %s",
                    newBom.getVersion().toLowerCase()
            );
        }

        return "Alteração na B.O.M.";
    }
}