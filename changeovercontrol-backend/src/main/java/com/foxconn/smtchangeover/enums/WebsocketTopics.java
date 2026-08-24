package com.foxconn.smtchangeover.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum WebsocketTopics {
    NEW_WORK_ORDER("/topic/new-work-order"),
    NEW_WORK_ORDER_WITH_SAME_SAP_NUMBER("/topic/new-work-order-with-same-sap-number"),
    WORK_ORDER_PRIORITY_UPDATED("/topic/work-order-priority-updated"),
    WORK_ORDER_STATUS_UPDATED("/topic/work-order-status-updated"),

    FEEDER_LIST_CREATED("/topic/new-feeder-list"),
    FEEDER_LIST_UPDATED("/topic/feeder-list-updated"),

    WF_CREATED("/topic/wf-created"),

    TR_ITEM("/topic/tr-item"),
    TR_ITEM_CREATED("/topic/tr-item-created"),
    TR_ITEM_STARTED("/topic/tr-item-started"),
    TR_ITEM_DELIVERED("/topic/tr-item-delivered"),

    CHECKLIST_CREATED("/topic/checklist-created"),
    CHECKLIST_OPERATION_STARTED("/topic/checklist-operation-started"),
    CHECKLIST_OPERATION_ENDED("/topic/checklist-operation-ended"),
    CHECKLIST_OPERATION_RESULT_STARTED("/topic/checklist-op-result-started"),
    CHECKLIST_OPERATION_RESULT_UPDATED("/topic/checklist-op-result-updated"),
    CHECKLIST_OPERATION_RESULT_REPORT_CREATED("/topic/checklist-op-result-report-created"),
    CHECKLIST_OCCURRENCE_CREATED("/topic/checklist-occurrence-created"),
    CHECKLIST_OPERATION_RESULT_ESCALATED("/topic/checklist-op-result-escalated"),

    ASSEMBLY_CREATED("/topic/assembly-created"),
    ASSEMBLY_STARTED("/topic/assembly-started"),
    ASSEMBLY_PAUSED("/topic/assembly-paused"),
    ASSEMBLY_RESUMED("/topic/assembly-resumed"),
    ASSEMBLY_FINISHED("/topic/assembly-finished"),
    ASSEMBLY_RESET("/topic/assembly-reset"),
    ASSEMBLY_MATERIAL_UPDATED("/topic/assembly-material-updated"),

    BOM_CREATED("/topic/new-bom"),
    BOM_UPDATE("/topic/update-bom"),

    WAHA_MONITOR_UPDATE("/topic/waha-monitor-update");

    private final String topic;
}