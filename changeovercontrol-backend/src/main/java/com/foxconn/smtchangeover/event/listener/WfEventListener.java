package com.foxconn.smtchangeover.event.listener;

import com.foxconn.smtchangeover.controller.WebsocketController;
import com.foxconn.smtchangeover.event.emit.wf.WfCreatedEvent;
import com.foxconn.smtchangeover.event.emit.wf.WfUnifiedViewCreatedEvent;
import com.foxconn.smtchangeover.event.emit.wf.WfUpdatedEvent;
import com.foxconn.smtchangeover.service.TrItemService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class WfEventListener {
    private final TrItemService trItemService;
    private final WebsocketController websocketController;


    @EventListener
    public void handleWFCreatedEvent(WfCreatedEvent event) {
        trItemService.updateTrItemByWf(event.wf());
    }

    @EventListener
    public void handleWfUnifiedViewCreatedEvent(WfUnifiedViewCreatedEvent event) {
        websocketController.wfCreatedNotification(event);
    }

    @EventListener
    public void handleWfUpdatedEvent(WfUpdatedEvent event) {
        trItemService.updateTrItemByWf(event.wf());
    }
}