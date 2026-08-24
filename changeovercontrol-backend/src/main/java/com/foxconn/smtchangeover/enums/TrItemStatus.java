package com.foxconn.smtchangeover.enums;

import com.foxconn.smtchangeover.interfaces.TrStatusTransition;
import com.foxconn.smtchangeover.model.TrItem;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Getter
@AllArgsConstructor
public enum TrItemStatus implements TrStatusTransition {
    NO_STARTED("Separação Não Iniciada") {
        @Override
        public TrItemStatus noStarted(TrItem trItem) {
            return NO_STARTED;
        }

        @Override
        public TrItemStatus inProgress(TrItem trItem) {
            logChangeStatus(trItem.getStatus(), IN_PROGRESS);
            return IN_PROGRESS;
        }

        @Override
        public TrItemStatus cancelled(TrItem trItem) {
            logChangeStatus(trItem.getStatus(), CANCELLED);
            return CANCELLED;
        }

        @Override
        public TrItemStatus completed(TrItem trItem) {
            logChangeStatus(trItem.getStatus(), COMPLETED);
            return COMPLETED;
        }
    },

    IN_PROGRESS("Separação Iniciada") {
        @Override
        public TrItemStatus inProgress(TrItem trItem) {
            return IN_PROGRESS;
        }

        @Override
        public TrItemStatus noStarted(TrItem trItem) {
            logChangeStatus(trItem.getStatus(), NO_STARTED);
            return NO_STARTED;
        }

        @Override
        public TrItemStatus completed(TrItem trItem) {
            logChangeStatus(trItem.getStatus(), COMPLETED);
            return COMPLETED;
        }

        @Override
        public TrItemStatus cancelled(TrItem trItem) {
            logChangeStatus(trItem.getStatus(), CANCELLED);
            return CANCELLED;
        }
    },

    CANCELLED("Separação Cancelada") {
        @Override
        public TrItemStatus noStarted(TrItem trItem) {
            logChangeStatus(trItem.getStatus(), NO_STARTED);
            return NO_STARTED;
        }
    },

    COMPLETED("Separação Concluída") {
        @Override
        public TrItemStatus noStarted(TrItem trItem) {
            logChangeStatus(trItem.getStatus(), NO_STARTED);
            return NO_STARTED;
        }
    };

    private final String filterKey;

    private static void logChangeStatus(TrItemStatus status, TrItemStatus next) {
        log.info("Movido de {} para {}", status, next);
    }
}