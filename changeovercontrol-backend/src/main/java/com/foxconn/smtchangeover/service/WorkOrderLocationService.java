package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.enums.AssemblyStatus;
import com.foxconn.smtchangeover.enums.TrItemStatus;
import com.foxconn.smtchangeover.model.WorkOrderLocation;
import com.foxconn.smtchangeover.repository.WorkOrderLocationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class WorkOrderLocationService {
    private final WorkOrderLocationRepository workOrderLocationRepository;


    public String currentLocationWorkOrder(Long id) {
        WorkOrderLocation view = workOrderLocationRepository.findById(id).orElse(null);
        if (view == null) return "ERROR";

        return switch (view.getCurrentLocation()) {
            case "ASSEMBLY" -> resolveAssemblyStatus(view.getDetailedStatus());
            case "WAREHOUSE" -> resolveWarehouseStatus(view.getDetailedStatus());
            case "KITING WF" -> "Feeder List Gerado";
            case "FEEDER" -> "BOM Carregado";
            case "BOM" -> !view.isHasBom() ? "BOM não Carregado" : "Aguardando Feeder";
            default -> "Status desconhecido";
        };
    }

    private String resolveAssemblyStatus(String detailedStatus) {
        if (AssemblyStatus.COMPLETED.name().equals(detailedStatus)) return "Montagem Finalizada";
        if (AssemblyStatus.IN_PROGRESS.name().equals(detailedStatus)) return "Montagem Iniciada";
        return "Separação Finalizada"; // Assumindo que NOT_STARTED na montagem significa que saiu do almoxarifado
    }

    private String resolveWarehouseStatus(String detailedStatus) {
        if (TrItemStatus.NO_STARTED.name().equals(detailedStatus)) return "Tr Gerado";
        if (TrItemStatus.IN_PROGRESS.name().equals(detailedStatus)) return "Em Separação";
        return "WF Gerada";
    }
}