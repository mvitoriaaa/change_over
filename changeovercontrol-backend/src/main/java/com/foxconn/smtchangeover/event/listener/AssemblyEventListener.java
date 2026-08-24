package com.foxconn.smtchangeover.event.listener;

import com.foxconn.smtchangeover.controller.WebsocketController;
import com.foxconn.smtchangeover.dto.assembly.AssemblyResponseDTO;
import com.foxconn.smtchangeover.dto.assembly.AssemblyStartRequestDTO;
import com.foxconn.smtchangeover.event.emit.assembly.*;
import com.foxconn.smtchangeover.event.emit.tr.TrDeliveryUpdatedEvent;
import com.foxconn.smtchangeover.service.AssemblyService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class AssemblyEventListener {

    private final WebsocketController websocketController;
    private final AssemblyService assemblyService;

    @EventListener
    public void handleAssemblyCreatedEvent(AssemblyCreatedRequestEvent event) {
        log.info("Recebendo evento de AssemblyCreatedEvent para Work Order: {}",
                event.workOrderId());
        assemblyService.startAssembly(AssemblyStartRequestDTO.builder().workOrderId(event.workOrderId()).build());
        //   websocketController.assemblyCreatedNotification(event);
    }

    @EventListener
    public void handleAssemblyStartedEvent(AssemblyStartedEvent event) {
        websocketController.assemblyStartedNotification(event);
    }

    @EventListener
    public void handleAssemblyPausedEvent(AssemblyPausedEvent event) {
        websocketController.assemblyPausedNotification(event);
    }

    @EventListener
    public void handleAssemblyResumedEvent(AssemblyResumedEvent event) {
        websocketController.assemblyResumedNotification(event);
    }

    @EventListener
    public void handleAssemblyFinishedEvent(AssemblyFinishedEvent event) {
        websocketController.assemblyFinishedNotification(event);
    }

    @EventListener
    public void handleAssemblyMaterialUpdatedEvent(AssemblyMaterialUpdatedEvent event) {
        websocketController.assemblyMaterialUpdatedNotification(
                AssemblyResponseDTO.fromEntity(event.assembly())
        );
    }

    @EventListener
    public void handleTrDeliveryUpdated(TrDeliveryUpdatedEvent event) {
        log.info("TrDelivery updated: WorkOrder={}, NewPercentage={}",
                event.workOrderId(), event.newDeliveryPercentage());

        try {
            assemblyService.updateMaterialReceivedPercentage(
                    event.workOrderId(),
                    event.newDeliveryPercentage()
            );
        } catch (Exception e) {
            log.error("Failed to update assembly material percentage: {}", e.getMessage());
        }
    }
}