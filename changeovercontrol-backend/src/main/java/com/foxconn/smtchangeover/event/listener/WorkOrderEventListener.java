package com.foxconn.smtchangeover.event.listener;

import com.foxconn.smtchangeover.controller.WebsocketController;
import com.foxconn.smtchangeover.dto.register.lineSmt.LineSmtRequestDTO;
import com.foxconn.smtchangeover.event.emit.workOrder.*;
import com.foxconn.smtchangeover.model.WorkOrder;
import com.foxconn.smtchangeover.service.*;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@AllArgsConstructor
public class WorkOrderEventListener {

    private final WebsocketController websocketController;
    private final FeederListService feederListService;
    private final BomService bomService;
    private final TrItemService trItemService;
    private final WfService wfService;
    private final LineSmtService lineSmtService;
    private final WorkOrderNotificationService workOrderNotificationService;

    @EventListener
    public void handleWorkOrderCreatedEvent(WorkOrderCreatedEvent event) {
        WorkOrderEventListener.log.info("Recebendo evento de WorkOrderCreatedEvent...");
        WorkOrder workOrder = event.workOrder();

        websocketController.workOrderCreatedNotification(event);
        bomService.setBomToWorkOrder(workOrder);
        feederListService.setFeederListToWorkOrder(workOrder);

        lineSmtService.createSmtLine(
                LineSmtRequestDTO.builder()
                        .name(workOrder.getSmtLine())
                        .description("Linha SMT criada automaticamente")
                        .build()
        );
        workOrderNotificationService.notifyWorkOrderCreated(workOrder);
    }

    @EventListener
    public void handleWorkOrderWithSameSapNumberCreatedEvent(WorkOrderWithSameSapNumberCreatedEvent event) {
        WorkOrderEventListener.log.info("Recebendo evento de WorkOrderWithSameSapNumberCreatedEvent...");
        websocketController.workOrderWithSameSapNumberCreatedNotification(event);
    }

    @EventListener
    public void handleWorkOrderPriorityUpdatedEvent(WorkOrderPriorityUpdatedEvent event) {
        WorkOrderEventListener.log.info("Recebendo evento de WorkOrderPriorityUpdatedEvent...");
        websocketController.workOrderPriorityUpdatedNotification(event);
    }

    @EventListener
    public void handleWorkOrderStatusUpdatedEvent(WorkOrderStatusUpdatedEvent event) {
        WorkOrderEventListener.log.info("Recebendo evento de WorkOrderStatusUpdatedEvent...");
        websocketController.workOrderStatusUpdatedNotification(event);
    }

    @EventListener
    public void handleWorkOrderCanceledEvent(WorkOrderCanceledEvent event) {
        WorkOrderEventListener.log.info("Recebendo evento de Cancelamento de Work Order...");
        wfService.cancelWfByWorkOrder(event.workOrder());
        trItemService.cancelTrItemByWorkOrder(event.workOrder());
    }
}