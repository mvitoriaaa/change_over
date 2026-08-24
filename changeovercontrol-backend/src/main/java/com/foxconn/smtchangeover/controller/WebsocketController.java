package com.foxconn.smtchangeover.controller;

import com.foxconn.smtchangeover.dto.assembly.AssemblyResponseDTO;
import com.foxconn.smtchangeover.dto.bom.BomResponseDTO;
import com.foxconn.smtchangeover.dto.checklist.ChecklistOperationEndDTO;
import com.foxconn.smtchangeover.dto.checklist.ChecklistOperationResultEscalationDTO;
import com.foxconn.smtchangeover.dto.checklist.ChecklistOperationStartDTO;
import com.foxconn.smtchangeover.dto.feederList.FeederListResponseDTO;
import com.foxconn.smtchangeover.dto.trItem.TrItemEventResponse;
import com.foxconn.smtchangeover.dto.wfView.WfViewResponseDTO;
import com.foxconn.smtchangeover.dto.workOrder.WorkOrderResponseDTO;
import com.foxconn.smtchangeover.enums.WebsocketTopics;
import com.foxconn.smtchangeover.event.emit.assembly.*;
import com.foxconn.smtchangeover.event.emit.bom.BomCreatedEvent;
import com.foxconn.smtchangeover.event.emit.checkList.ChecklistCreatedEvent;
import com.foxconn.smtchangeover.event.emit.checkList.ChecklistOperationResultReportCreateEvent;
import com.foxconn.smtchangeover.event.emit.checkList.ChecklistOperationResultStartEvent;
import com.foxconn.smtchangeover.event.emit.checkList.ChecklistOperationResultUpdateEvent;
import com.foxconn.smtchangeover.event.emit.feederList.FeederListCreatedEvent;
import com.foxconn.smtchangeover.event.emit.feederList.FeederListUpdatedEvent;
import com.foxconn.smtchangeover.event.emit.tr.TrItemCreatedEvent;
import com.foxconn.smtchangeover.event.emit.tr.TrItemDeliveredEvent;
import com.foxconn.smtchangeover.event.emit.tr.TrItemEvent;
import com.foxconn.smtchangeover.event.emit.tr.TrItemStartedEvent;
import com.foxconn.smtchangeover.event.emit.wf.WfUnifiedViewCreatedEvent;
import com.foxconn.smtchangeover.event.emit.workOrder.WorkOrderCreatedEvent;
import com.foxconn.smtchangeover.event.emit.workOrder.WorkOrderPriorityUpdatedEvent;
import com.foxconn.smtchangeover.event.emit.workOrder.WorkOrderStatusUpdatedEvent;
import com.foxconn.smtchangeover.event.emit.workOrder.WorkOrderWithSameSapNumberCreatedEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

@Slf4j
@Controller
public class WebsocketController {
    private final SimpMessagingTemplate messagingTemplate;

    public WebsocketController(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    public void bomCreatedNotification(BomCreatedEvent event) {
        WebsocketController.log.info("BomCreatedEvent received! Sending websocket notification...");
        messagingTemplate.convertAndSend(
                WebsocketTopics.BOM_CREATED.getTopic(),
                BomResponseDTO.fromEntity(event.bom())
        );
    }

    public void bomUpdateNotification(BomCreatedEvent event) {
        WebsocketController.log.info("BomUpdateEvent received! Sending websocket notification...");
        messagingTemplate.convertAndSend(
                WebsocketTopics.BOM_UPDATE.getTopic(),
                BomResponseDTO.fromEntity(event.bom())
        );
    }

    public void workOrderCreatedNotification(WorkOrderCreatedEvent event) {
        WebsocketController.log.info("WorkOrderCreatedEvent received! Sending WebSocket notification...");
        messagingTemplate.convertAndSend(
                WebsocketTopics.NEW_WORK_ORDER.getTopic(),
                WorkOrderResponseDTO.fromEntity(event.workOrder())
        );
    }

    public void workOrderWithSameSapNumberCreatedNotification(WorkOrderWithSameSapNumberCreatedEvent event) {
        WebsocketController.log.info("WorkOrderWithSameSapNumberCreatedEvent received! Sending WebSocket notification...");
        messagingTemplate.convertAndSend(
                WebsocketTopics.NEW_WORK_ORDER_WITH_SAME_SAP_NUMBER.getTopic(),
                WorkOrderResponseDTO.fromEntity(event.workOrder())
        );
    }

    public void workOrderPriorityUpdatedNotification(WorkOrderPriorityUpdatedEvent event) {
        WebsocketController.log.info("WorkOrderPriorityUpdatedEvent received! Sending WebSocket notification...");
        messagingTemplate.convertAndSend(
                WebsocketTopics.WORK_ORDER_PRIORITY_UPDATED.getTopic(),
                event
        );
    }

    public void workOrderStatusUpdatedNotification(WorkOrderStatusUpdatedEvent event) {
        WebsocketController.log.info("WorkOrderStatusUpdatedEvent received! Sending WebSocket notification...");
        messagingTemplate.convertAndSend(
                WebsocketTopics.WORK_ORDER_STATUS_UPDATED.getTopic(),
                event
        );
    }

    public void feederListCreatedNotification(FeederListCreatedEvent event) {
        WebsocketController.log.info("FeederListCreatedEvent received! Sending WebSocket notification...");
        messagingTemplate.convertAndSend(
                WebsocketTopics.FEEDER_LIST_CREATED.getTopic(),
                FeederListResponseDTO.fromEntity(event.feederList())
        );
    }

    public void feederListUpdatedNotification(FeederListUpdatedEvent event) {
        WebsocketController.log.info("FeederListUpdatedEvent received! Sending WebSocket notification...");
        messagingTemplate.convertAndSend(
                WebsocketTopics.FEEDER_LIST_UPDATED.getTopic(),
                FeederListResponseDTO.fromEntity(event.feederList())
        );
    }

    public void wfCreatedNotification(WfUnifiedViewCreatedEvent event) {
        WebsocketController.log.info("WF Created");
        messagingTemplate.convertAndSend(
                WebsocketTopics.WF_CREATED.getTopic(),
                WfViewResponseDTO.fromView(event.wfUnifiedView())
        );
    }

    public void trItemCreatedNotification(TrItemCreatedEvent event) {
        WebsocketController.log.info("TrItemCreatedEvent received! Sending WebSocket notification...");
        messagingTemplate.convertAndSend(
                WebsocketTopics.TR_ITEM_CREATED.getTopic(),
                TrItemEventResponse.fromEvent(event)
        );
    }

    public void trItemStartedNotification(TrItemStartedEvent event) {
        WebsocketController.log.info("TrItemStartedEvent received! Sending WebSocket notification...");
        messagingTemplate.convertAndSend(
                WebsocketTopics.TR_ITEM_STARTED.getTopic(),
                TrItemEventResponse.fromEvent(event)
        );
    }

    public void trItemDeliveredNotification(TrItemDeliveredEvent event) {
        WebsocketController.log.info("TrItemDeliveredEvent received! Sending WebSocket notification...");
        messagingTemplate.convertAndSend(
                WebsocketTopics.TR_ITEM_DELIVERED.getTopic(),
                TrItemEventResponse.fromEvent(event)
        );
    }

    public void trItemUpdatedNotification(TrItemEvent event) {
        WebsocketController.log.info("TrItemUpdatedEvent received! Sending WebSocket notification...");
        messagingTemplate.convertAndSend(
                WebsocketTopics.TR_ITEM.getTopic(),
                TrItemEventResponse.fromEvent(event)
        );
    }

    public void checklistCreatedNotification(ChecklistCreatedEvent event) {
        WebsocketController.log.info("ChecklistCreatedEvent received! Sending WebSocket notification...");
        messagingTemplate.convertAndSend(
                WebsocketTopics.CHECKLIST_CREATED.getTopic(),
                event
        );
    }

    public void checklistOperationStartedNotification(ChecklistOperationStartDTO event) {
        WebsocketController.log.info("ChecklistOperationStartEvent received! Sending WebSocket notification...");
        messagingTemplate.convertAndSend(
                WebsocketTopics.CHECKLIST_OPERATION_STARTED.getTopic(),
                event
        );
    }

    public void checklistOperationEndedNotification(ChecklistOperationEndDTO event) {
        WebsocketController.log.info("ChecklistOperationEndEvent received! Sending WebSocket notification...");
        messagingTemplate.convertAndSend(
                WebsocketTopics.CHECKLIST_OPERATION_ENDED.getTopic(),
                event
        );
    }

    public void checklistOperationResultStartedNotification(ChecklistOperationResultStartEvent event) {
        WebsocketController.log.info("ChecklistOperationResultStartEvent received! Sending WebSocket notification...");
        messagingTemplate.convertAndSend(
                WebsocketTopics.CHECKLIST_OPERATION_RESULT_STARTED.getTopic(),
                event
        );
    }

    public void checklistOperationResultUpdatedNotification(ChecklistOperationResultUpdateEvent event) {
        System.out.println("thales tava aqui: " + event);

        WebsocketController.log.info("ChecklistOperationResultUpdateEvent received! Sending WebSocket notification...");
        messagingTemplate.convertAndSend(
                WebsocketTopics.CHECKLIST_OPERATION_RESULT_UPDATED.getTopic(),
                event
        );
    }

    public void checklistOperationResultReportCreateNotification(ChecklistOperationResultReportCreateEvent event) {
        WebsocketController.log.info("ChecklistOperationResultReportCreateEvent received! Sending WebSocket notification...");
        messagingTemplate.convertAndSend(
                WebsocketTopics.CHECKLIST_OPERATION_RESULT_REPORT_CREATED.getTopic(),
                event
        );
    }

    public void checklistOperationResultEscalatedNotification(ChecklistOperationResultEscalationDTO dto) {
        WebsocketController.log.info("ChecklistOperationResultEscalated: operationId={} resultIds={}",
                dto.getChecklistOperationId(), dto.getEscalatedResultIds());
        messagingTemplate.convertAndSend(
                WebsocketTopics.CHECKLIST_OPERATION_RESULT_ESCALATED.getTopic(),
                dto
        );
    }

    public void assemblyCreatedNotification(AssemblyCreatedEvent event) {
        log.info("AssemblyCreatedEvent received! Sending WebSocket notification...");
        messagingTemplate.convertAndSend(
                WebsocketTopics.ASSEMBLY_CREATED.getTopic(),
                AssemblyResponseDTO.fromEntity(event.assembly())
        );
    }

    public void assemblyStartedNotification(AssemblyStartedEvent event) {
        log.info("AssemblyStartedEvent received! Sending WebSocket notification...");
        messagingTemplate.convertAndSend(
                WebsocketTopics.ASSEMBLY_STARTED.getTopic(),
                AssemblyResponseDTO.fromEntity(event.assembly())
        );
    }

    public void assemblyPausedNotification(AssemblyPausedEvent event) {
        log.info("AssemblyPausedEvent received! Sending WebSocket notification...");
        messagingTemplate.convertAndSend(
                WebsocketTopics.ASSEMBLY_PAUSED.getTopic(),
                AssemblyResponseDTO.fromEntity(event.assembly())
        );
    }

    public void assemblyResumedNotification(AssemblyResumedEvent event) {
        log.info("AssemblyResumedEvent received! Sending WebSocket notification...");
        messagingTemplate.convertAndSend(
                WebsocketTopics.ASSEMBLY_RESUMED.getTopic(),
                AssemblyResponseDTO.fromEntity(event.assembly())
        );
    }

    public void assemblyFinishedNotification(AssemblyFinishedEvent event) {
        log.info("AssemblyFinishedEvent received! Sending WebSocket notification...");
        messagingTemplate.convertAndSend(
                WebsocketTopics.ASSEMBLY_FINISHED.getTopic(),
                AssemblyResponseDTO.fromEntity(event.assembly())
        );
    }

    public void assemblyMaterialUpdatedNotification(AssemblyResponseDTO assemblyResponseDTO) {
        log.info("AssemblyMaterialUpdatedEvent received! Sending WebSocket notification...");
        messagingTemplate.convertAndSend(
                WebsocketTopics.ASSEMBLY_MATERIAL_UPDATED.getTopic(),
                assemblyResponseDTO
        );
    }
}