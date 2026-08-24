package com.foxconn.smtchangeover.enums;

import com.foxconn.smtchangeover.interfaces.WfStatusTransition;
import com.foxconn.smtchangeover.model.Wf;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public enum WfStatus implements WfStatusTransition {
    IN_PROGRESS {
        @Override
        public WfStatus completed(Wf wf) {
            logChangeStatus(wf.getStatus(), COMPLETED);
            return COMPLETED;
        }

        @Override
        public WfStatus cancelled(Wf wf) {
            logChangeStatus(wf.getStatus(), CANCELLED);
            return CANCELLED;
        }
    },
    COMPLETED {
        @Override
        public WfStatus inProgress(Wf wf) {
            logChangeStatus(wf.getStatus(), IN_PROGRESS);
            return IN_PROGRESS;
        }

        @Override
        public WfStatus cancelled(Wf wf) {
            logChangeStatus(wf.getStatus(), CANCELLED);
            return CANCELLED;
        }
    },

    CANCELLED,

    ;

    private static void logChangeStatus(WfStatus status, WfStatus next) {
        log.info("Movido de {} para {}", status, next);
    }
}
