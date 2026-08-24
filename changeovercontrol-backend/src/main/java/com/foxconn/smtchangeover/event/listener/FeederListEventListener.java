package com.foxconn.smtchangeover.event.listener;

import com.foxconn.smtchangeover.controller.WebsocketController;
import com.foxconn.smtchangeover.event.emit.feederList.FeederListCreatedEvent;
import com.foxconn.smtchangeover.event.emit.feederList.FeederListUpdatedEvent;
import com.foxconn.smtchangeover.service.BomService;
import com.foxconn.smtchangeover.service.WfService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class FeederListEventListener {
    private final BomService bomService;
    private final WfService wfService;
    private final WebsocketController websocketController;


    @EventListener
    public void handleFeederListCreatedEvent(FeederListCreatedEvent event) {
        bomService.setBomToFeederList(event.feederList());
        websocketController.feederListCreatedNotification(event);
    }

    @EventListener
    public void handleFeederListUpdatedEvent(FeederListUpdatedEvent event) {
        websocketController.feederListUpdatedNotification(event);
    }
}