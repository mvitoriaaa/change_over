package com.foxconn.smtchangeover.event.emit.tr;

import com.foxconn.smtchangeover.model.TrItem;

public record TrItemDeliveredEvent(
        TrItem trItem,
        String message
) implements TrEvent {
}