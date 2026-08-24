package com.foxconn.smtchangeover.history.messageFormatter;

import com.foxconn.smtchangeover.model.Bom;
import com.foxconn.smtchangeover.model.FeederList;
import com.foxconn.smtchangeover.repository.BomRepository;
import com.foxconn.smtchangeover.service.BomService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@AllArgsConstructor
public class FeederListMessageFormatter implements HistoryMessageFormatter {
    private final BomService bomService;
    private final BomRepository bomRepository;

    @Override
    public boolean supports(Class<?> clazz) {
        return FeederList.class.isAssignableFrom(clazz);
    }

    private String formatVersion(String version) {
        String returnValue = "";
        try {
            int resultado = Integer.parseInt(version);
            returnValue = String.format("%02d", resultado);
        } catch (Exception e) {
            returnValue = version;
        }
        return returnValue;
    }

    @Override
    public String format(
            String propertyName,
            Object oldValue,
            Object newValue
    ) {
        FeederList oldFeederList = (FeederList) oldValue;
        FeederList newFeederList = (FeederList) newValue;

        if (newFeederList.getId() == null) {
            return String.format(
                    "BOM carregada %s",
                    newFeederList.getBom().getVersion().toLowerCase()
            );
        }

        if (propertyName == null) {
            if (oldFeederList == null) {
                return String.format(
                        "Feeder List gerado versão %s",
                        formatVersion(newFeederList.getVersion())
                );
            }

            return String.format(
                    "Feeder List atualizado para versão %s",
                    formatVersion(newFeederList.getVersion())
            );
        }

        if (propertyName.equals("isCreatedByLastBom") && !newFeederList.getIsCreatedByLastBom()) {
            Optional<Bom> optionalBom = bomRepository.findNextBom(newFeederList.getId(), newFeederList.getPartNumber());
            Bom bom = optionalBom.orElse(bomService.findCurrentBomByPartNumber(newFeederList.getPartNumber()).orElse(null));

            return String.format(
                    "BOM atualizada para %s",
                    bom.getVersion().toLowerCase()
            );
        }

        if (propertyName.equals("workOrders")) {
            return String.format("Work criada com Feeder List versão %s",
                    formatVersion(newFeederList.getVersion())
            );
        }

        return "Alteração no Feeder List";
    }
}