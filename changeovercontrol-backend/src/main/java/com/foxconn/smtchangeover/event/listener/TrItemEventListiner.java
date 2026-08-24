package com.foxconn.smtchangeover.event.listener;

import com.foxconn.smtchangeover.controller.WebsocketController;
import com.foxconn.smtchangeover.event.emit.tr.TrItemCreatedEvent;
import com.foxconn.smtchangeover.event.emit.tr.TrItemDeliveredEvent;
import com.foxconn.smtchangeover.event.emit.tr.TrItemEvent;
import com.foxconn.smtchangeover.event.emit.tr.TrItemStartedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TrItemEventListiner {
    private final WebsocketController websocketController;

    @EventListener
    public void handleTrItemCreatedEvent(TrItemCreatedEvent event) {
        websocketController.trItemCreatedNotification(event);
    }

    @EventListener
    public void handleTrItemStartedEvent(TrItemStartedEvent event) {
        websocketController.trItemStartedNotification(event);
    }

    @EventListener
    public void handleTrItemDeliveredEvent(TrItemDeliveredEvent event) {
        websocketController.trItemDeliveredNotification(event);
    }

    @EventListener
    public void handleTrItemUpdatedEvent(TrItemEvent event) {
        websocketController.trItemUpdatedNotification(event);
    }
}