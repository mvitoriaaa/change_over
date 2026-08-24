package com.foxconn.smtchangeover.event.emit.tr;

import com.foxconn.smtchangeover.model.TrItem;

public interface TrEvent {
    TrItem trItem();

    String message();
}