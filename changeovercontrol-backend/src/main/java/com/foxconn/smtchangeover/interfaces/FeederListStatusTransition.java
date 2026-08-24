package com.foxconn.smtchangeover.interfaces;

import com.foxconn.smtchangeover.enums.FeederListStatus;
import com.foxconn.smtchangeover.model.FeederList;

public interface FeederListStatusTransition {
    default FeederListStatus inProgress(FeederList feederList) {
        String message = String.format("Não é possível mover para %s a partir de %s.", FeederListStatus.IN_PROGRESS, feederList.getStatus());
        throw new IllegalStateException(message);
    }

    default FeederListStatus completed(FeederList feederList) {
        String message = String.format("Não é possível mover para %s a partir de %s.", FeederListStatus.COMPLETED, feederList.getStatus());
        throw new IllegalStateException(message);
    }
}