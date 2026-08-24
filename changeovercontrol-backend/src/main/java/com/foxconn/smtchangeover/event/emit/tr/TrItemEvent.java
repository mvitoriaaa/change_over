package com.foxconn.smtchangeover.event.emit.tr;

import com.foxconn.smtchangeover.model.TrItem;

public record TrItemEvent(
        TrItem trItem,
        String message
) implements TrEvent {
}