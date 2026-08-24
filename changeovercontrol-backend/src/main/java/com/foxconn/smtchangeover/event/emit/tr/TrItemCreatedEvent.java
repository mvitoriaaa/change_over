package com.foxconn.smtchangeover.event.emit.tr;

import com.foxconn.smtchangeover.model.TrItem;

public record TrItemCreatedEvent(
        TrItem trItem,
        String message
) implements TrEvent {
}