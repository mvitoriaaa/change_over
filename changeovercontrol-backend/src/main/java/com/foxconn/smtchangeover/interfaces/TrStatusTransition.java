package com.foxconn.smtchangeover.interfaces;

import com.foxconn.smtchangeover.enums.TrItemStatus;
import com.foxconn.smtchangeover.model.TrItem;

public interface TrStatusTransition {
    default TrItemStatus noStarted(TrItem trItem) {
        String message = String.format("Não é possível mover para %s a partir de %s.", TrItemStatus.NO_STARTED, trItem.getStatus());
        throw new IllegalStateException(message);
    }

    default TrItemStatus inProgress(TrItem trItem) {
        String message = String.format("Não é possível mover para %s a partir de %s.", TrItemStatus.IN_PROGRESS, trItem.getStatus());
        throw new IllegalStateException(message);
    }

    default TrItemStatus completed(TrItem trItem) {
        String message = String.format("Não é possível mover para %s a partir de %s.", TrItemStatus.COMPLETED, trItem.getStatus());
        throw new IllegalStateException(message);
    }

    default TrItemStatus cancelled(TrItem trItem) {
        String message = String.format("Não é possível mover para %s a partir de %s.", TrItemStatus.CANCELLED, trItem.getStatus());
        throw new IllegalStateException(message);
    }
}