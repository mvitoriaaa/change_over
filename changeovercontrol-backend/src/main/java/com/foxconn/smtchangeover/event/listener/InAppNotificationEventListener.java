package com.foxconn.smtchangeover.event.listener;

import com.foxconn.smtchangeover.event.emit.bom.BomCreatedEvent;
import com.foxconn.smtchangeover.event.emit.checkList.*;
import com.foxconn.smtchangeover.event.emit.workOrder.WorkOrderCanceledEvent;
import com.foxconn.smtchangeover.service.BomNotificationService;
import com.foxconn.smtchangeover.service.ChecklistInAppNotificationService;
import com.foxconn.smtchangeover.service.WorkOrderNotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class InAppNotificationEventListener {

    private final WorkOrderNotificationService workOrderNotificationService;
    private final BomNotificationService bomNotificationService;
//    private final FeederListNotificationService feederListNotificationService;
//    private final TrItemNotificationService trItemNotificationService;
//    private final AssemblyNotificationService assemblyNotificationService;
    private final ChecklistInAppNotificationService checklistInAppNotificationService;

    // ── Work Order ────────────────────────────────────────────────────────────

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onWorkOrderCancelled(WorkOrderCanceledEvent event) {
        log.debug("[INAPP-LISTENER] WorkOrderCanceledEvent | WO={}", event.workOrder().getWoSapNumber());
        workOrderNotificationService.notifyWorkOrderCancelled(event.workOrder());
    }

    // ── BOM ──────────────────────────────────────────────────────────────────

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onBomCreated(BomCreatedEvent event) {
        log.debug("[INAPP-LISTENER] BomCreatedEvent | isUpdate={} BOM={}", event.isUpdate(), event.bom().getId());
        if (event.isUpdate()) {
            bomNotificationService.notifyBomUpdated(event.bom());
        } else {
            bomNotificationService.notifyBomCreated(event.bom());
        }
    }

//    // ── Feeder List ───────────────────────────────────────────────────────────
//
//    @Async
//    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
//    public void onFeederListUpdated(FeederListUpdatedEvent event) {
//        log.debug("[INAPP-LISTENER] FeederListUpdatedEvent | FeederList={}", event.feederList().getId());
//        feederListNotificationService.notifyFeederListUpdated(event.feederList());
//    }
//
//    // ── Separação (TrItem) ────────────────────────────────────────────────────
//
//    @Async
//    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
//    public void onTrItemStarted(TrItemStartedEvent event) {
//        log.debug("[INAPP-LISTENER] TrItemStartedEvent | TrItem={}", event.trItem().getId());
//        trItemNotificationService.notifyTrItemStarted(event.trItem());
//    }
//
//    @Async
//    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
//    public void onTrItemDelivered(TrItemDeliveredEvent event) {
//        log.debug("[INAPP-LISTENER] TrItemDeliveredEvent | TrItem={}", event.trItem().getId());
//        trItemNotificationService.notifyTrItemDelivered(event.trItem());
//    }
//
//    // ── Montagem (Assembly) ───────────────────────────────────────────────────
//
//    @Async
//    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
//    public void onAssemblyStarted(AssemblyStartedEvent event) {
//        log.debug("[INAPP-LISTENER] AssemblyStartedEvent | Assembly={}", event.assembly().getId());
//        assemblyNotificationService.notifyAssemblyStarted(event.assembly());
//    }
//
//    @Async
//    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
//    public void onAssemblyFinished(AssemblyFinishedEvent event) {
//        log.debug("[INAPP-LISTENER] AssemblyFinishedEvent | Assembly={}", event.assembly().getId());
//        assemblyNotificationService.notifyAssemblyFinished(event.assembly());
//    }

    // ── Checklist Template ────────────────────────────────────────────────────

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onChecklistPending(ChecklistPendingEvent event) {
        log.debug("[INAPP-LISTENER] ChecklistPendingEvent | checklistId={}", event.checklistId());
        checklistInAppNotificationService.notifyChecklistPending(event.checklistId());
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onChecklistApproved(ChecklistApprovedEvent event) {
        log.debug("[INAPP-LISTENER] ChecklistApprovedEvent | checklist={}", event.checklist().getId());
        checklistInAppNotificationService.notifyChecklistApproved(event.checklist());
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onChecklistRejected(ChecklistRejectedEvent event) {
        log.debug("[INAPP-LISTENER] ChecklistRejectedEvent | checklist={}", event.checklist().getId());
        checklistInAppNotificationService.notifyChecklistRejected(event.checklist());
    }

    // ── Checklist Operation (Execução) ────────────────────────────────────────

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onChecklistOperationStarted(ChecklistOperationStartEvent event) {
        log.debug("[INAPP-LISTENER] ChecklistOperationStartEvent | operationId={}", event.data().getIdChecklistOperation());
        checklistInAppNotificationService.notifyChecklistOperationStarted(event.data());
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onChecklistOperationFinished(ChecklistOperationEndEvent event) {
        log.debug("[INAPP-LISTENER] ChecklistOperationEndEvent | operationId={}", event.data().getId());
        checklistInAppNotificationService.notifyChecklistOperationFinished(event.data());
    }
}
