package com.foxconn.smtchangeover.enums;

import com.foxconn.smtchangeover.interfaces.FeederListStatusTransition;
import com.foxconn.smtchangeover.model.FeederList;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Getter
@AllArgsConstructor
public enum FeederListStatus implements FeederListStatusTransition {

    IN_PROGRESS("Separação Iniciada") {
        @Override
        public FeederListStatus inProgress(FeederList trItem) {
            return IN_PROGRESS;
        }

        @Override
        public FeederListStatus completed(FeederList trItem) {
            logChangeStatus(trItem.getStatus(), COMPLETED);
            return COMPLETED;
        }
    },

    COMPLETED("Separação Concluída") {
        @Override
        public FeederListStatus inProgress(FeederList trItem) {
            logChangeStatus(trItem.getStatus(), IN_PROGRESS);
            return IN_PROGRESS;
        }
    };

    private final String filterKey;

    private static void logChangeStatus(FeederListStatus status, FeederListStatus next) {
        log.info("Movido de {} para {}", status, next);
    }
}
