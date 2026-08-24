package com.foxconn.smtchangeover.event.listener;

import com.foxconn.smtchangeover.controller.WebsocketController;
import com.foxconn.smtchangeover.event.emit.bom.BomCreatedEvent;
import com.foxconn.smtchangeover.service.FeederListService;
import com.foxconn.smtchangeover.service.WfService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class BomEventListener {
    private final WfService wfService;
    private final FeederListService feederListService;
    private final WebsocketController websocketController;

    @EventListener()
    public void handleBomCreatedEvent(BomCreatedEvent event) {
        if (event.isUpdate()) {
            BomEventListener.log.info("Recebendo evento de BomUpdatedEvent...");
            websocketController.bomUpdateNotification(event);
        } else {
            BomEventListener.log.info("Recebendo evento de BomCreatedEvent...");
            websocketController.bomCreatedNotification(event);
        }
        feederListService.setFeederListNeedsBeGenerated(event.bom());
        wfService.setWfNeedsBeGenerated(event.bom());
    }
}