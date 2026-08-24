export enum WebsocketTopics {
  WO_PRIORITY_UPDATED = "/topic/work-order-priority-updated",
  WO_STATUS_UPDATED = "/topic/work-order-status-updated",
  WO_CREATED_WITH_SAME_SAP_NUMBER = "/topic/new-work-order-with-same-sap-number",
  WO_CREATED = "/topic/new-work-order",

  FEEDERlIST_CREATED = "/topic/new-feeder-list",
  FEEDERlIST_UPDATED = "/topic/feeder-list-updated",

  TR_ITEM = "/topic/tr-item",
  TR_ITEM_CREATED = "/topic/tr-item-created",
  TR_ITEM_STARTED = "/topic/tr-item-started",
  TR_ITEM_DELIVERED = "/topic/tr-item-delivered",

  WF_CREATED = "/topic/wf-created",

  BOM_CREATED = "/topic/new-bom",
  BOM_UPDATED = "/topic/update-bom",

  ASSEMBLY_STARTED = "/topic/assembly-started",
  ASSEMBLY_PAUSED = "/topic/assembly-paused",
  ASSEMBLY_RESUMED = "/topic/assembly-resumed",
  ASSEMBLY_FINISHED = "/topic/assembly-finished",
  ASSEMBLY_MATERIAL_UPDATED = "/topic/assembly-material-updated",
  ASSEMBLY_STATUS_UPDATED = "/topic/assembly-status-updated",

  CHECKLIST_CREATED = "/topic/checklist-created",
  CHECKLIST_OPERATION_STARTED = "/topic/checklist-operation-started",
  CHECKLIST_OPERATION_RESULT_STARTED = "/topic/checklist-op-result-started",
  CHECKLIST_OPERATION_RESULT_UPDATED = "/topic/checklist-op-result-updated",
  CHECKLIST_OPERATION_RESULT_REPORT_CREATED = "/topic/checklist-op-result-report-created",
  CHECKLIST_OCCURRENCE_CREATED = "/topic/checklist-occurrence-created",
  CHECKLIST_OPERATION_RESULT_ESCALATED = "/topic/checklist-op-result-escalated",
  CHECKLIST_OPERATION_ENDED = "/topic/checklist-operation-ended",

  USER_NOTIFICATIONS = "/user/queue/notifications"
}
