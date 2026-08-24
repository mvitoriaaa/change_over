package com.foxconn.smtchangeover.event.listener;

import com.foxconn.smtchangeover.controller.WebsocketController;
import com.foxconn.smtchangeover.dto.checklist.ChecklistOperationEndDTO;
import com.foxconn.smtchangeover.dto.checklist.ChecklistOperationStartDTO;
import com.foxconn.smtchangeover.event.emit.approvalUser.ChecklistStatusChangedToDraftEvent;
import com.foxconn.smtchangeover.event.emit.checkList.*;
import com.foxconn.smtchangeover.service.UserReviewChecklistService;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@AllArgsConstructor
public class ChecklistEventListener {

    private final WebsocketController websocketController;
    private final UserReviewChecklistService approvalService;

    @EventListener
    public void handleChecklistCreatedEvent(ChecklistCreatedEvent event) {
        websocketController.checklistCreatedNotification(event);
    }

    @EventListener
    public void handleChecklistApprovedEvent(ChecklistApprovedEvent event) {
        ChecklistEventListener.log.info("Recebendo evento de ChecklistApprovedEvent...");
    }

    @EventListener
    public void handleChecklistOperationStartEvent(ChecklistOperationStartEvent event) {
        ChecklistOperationStartDTO data = event.data();
        websocketController.checklistOperationStartedNotification(data);
    }

    @EventListener
    public void handleChecklistOperationEndEvent(ChecklistOperationEndEvent event) {
        ChecklistOperationEndDTO data = event.data();
        websocketController.checklistOperationEndedNotification(data);
    }

    @EventListener
    public void handleChecklistOperationResultStartEvent(ChecklistOperationResultStartEvent event) {
        websocketController.checklistOperationResultStartedNotification(event);
    }

    @EventListener
    public void handleChecklistOperationResultUpdateEvent(ChecklistOperationResultUpdateEvent event) {
        websocketController.checklistOperationResultUpdatedNotification(event);
    }

    @EventListener
    public void handleChecklistOperationResultReportCreateEvent(ChecklistOperationResultReportCreateEvent event) {
        websocketController.checklistOperationResultReportCreateNotification(event);
    }

    @EventListener
    public void handleChecklistStatusChangedToDraft(ChecklistStatusChangedToDraftEvent event) {
        approvalService.changeStatusUsersReviewChecklistToPending(event.checklist());
    }
}