package com.foxconn.smtchangeover.interfaces;

import com.foxconn.smtchangeover.enums.WfStatus;
import com.foxconn.smtchangeover.model.Wf;

public interface WfStatusTransition {

    default WfStatus completed(Wf wf) {
        String message = String.format("Não é possível mover para %s a partir de %s.", WfStatus.COMPLETED, wf.getStatus());
        throw new IllegalStateException(message);
    }

    default WfStatus cancelled(Wf wf) {
        String message = String.format("Não é possível mover para %s a partir de %s.", WfStatus.CANCELLED, wf.getStatus());
        throw new IllegalStateException(message);
    }
    default WfStatus inProgress(Wf wf) {
        String message = String.format("Não é possível mover para %s a partir de %s.", WfStatus.IN_PROGRESS, wf.getStatus());
        throw new IllegalStateException(message);
    }
}
