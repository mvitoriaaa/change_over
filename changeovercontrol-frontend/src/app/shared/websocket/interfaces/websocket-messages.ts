import {ApiWorkOrder} from '../../../models/workOrder';
import {WebsocketTopics} from '../enums/websocket-topics';
import {IBom} from '../../../models/BillOfMaterials';
import {
  IChecklistOccurrenceResponse,
  IChecklistResult,
  IChecklistResultReport,
  IDepartmentSummary
} from '../../../models/checklist-execution';
import {ApiFeederList} from '../../../models/feederList';
import {ApiWf} from '../../../models/Wf';
import {ApiTrItem} from '../../../models/trItem';
import {AssemblyViewResponseDTO} from '../../../services/montagem-service';

export interface websocketBodyWorkOrderPriorityUpdated {
  id: number;
  newPriority: number;
  workOrderId: number;
  timestamp: string;
}

export interface websocketBodyWorkOrderStatusUpdated {
  id: number;
  newStatus: string;
  workOrderId: number;
  timestamp: string;
}

export type websocketBodyNewWorkOrder = ApiWorkOrder;

export type websocketBodyWorkOrderCreatedWithSameSapNumber = ApiWorkOrder;

export interface websocketBodyFeederListCreated extends ApiFeederList {
}

export interface websocketBodyFeederListUpdated extends websocketBodyFeederListCreated {
}

export interface websocketBodyTrItem {
  trItem: ApiTrItem;
  message: string;
}

export interface websocketBodyChecklistCreated {
  message: string;
}

export interface websocketBodyBomCreated extends IBom {
  isUpdate: boolean;
}

export interface websocketBodyBomUpdated extends websocketBodyBomCreated {
}

export interface websocketBodyWfCreated extends ApiWf {
  message: string;
}

export interface websocketBodyAssemblyEvent extends AssemblyViewResponseDTO {
}

interface WebsocketChecklistOperationEvent {
  checklistOperationId: number;
}

export interface websocketBodyChecklistStartResultEvent extends WebsocketChecklistOperationEvent {
  departmentSummary:any ;
  result: IChecklistResult;
}

export interface websocketBodyChecklistUpdateResultEvent extends WebsocketChecklistOperationEvent {
  checklistOperationResult: IChecklistResult;
  departmentSummary: IDepartmentSummary[];
}

export interface websocketBodyChecklistCreateReportEvent extends WebsocketChecklistOperationEvent {
  checklistOperationResultReport: IChecklistResultReport
}

export interface websocketBodyChecklistEscalationEvent extends WebsocketChecklistOperationEvent {
  escalatedResultIds: number[];
}

export interface websocketBodyChecklistOperationEndedEvent {
  id: number;
  startTime: string;
  endTime: string;
  status: string;
  totalItems: number;
  completedItems: number;
}

export interface websocketBodyChecklistOperationStartedEvent {
  idChecklistOperation: number;
  linhaSmt: string;
}

export interface PushPayload {
  recipientId: number;
  contextType: string;
  contextId: number;
  subject: string;
  message: string;
  subjectEn: string;
  messageEn: string;
  createdAt: string;
}

export interface WebSocketMessageMap {
  [WebsocketTopics.WO_PRIORITY_UPDATED]: websocketBodyWorkOrderPriorityUpdated;
  [WebsocketTopics.WO_STATUS_UPDATED]: websocketBodyWorkOrderStatusUpdated;
  [WebsocketTopics.WO_CREATED]: websocketBodyNewWorkOrder;
  [WebsocketTopics.WO_CREATED_WITH_SAME_SAP_NUMBER]: websocketBodyWorkOrderCreatedWithSameSapNumber;
  [WebsocketTopics.FEEDERlIST_CREATED]: websocketBodyFeederListCreated;
  [WebsocketTopics.FEEDERlIST_UPDATED]: websocketBodyFeederListUpdated;
  [WebsocketTopics.TR_ITEM]: websocketBodyTrItem;
  [WebsocketTopics.TR_ITEM_CREATED]: websocketBodyTrItem;
  [WebsocketTopics.TR_ITEM_STARTED]: websocketBodyTrItem;
  [WebsocketTopics.TR_ITEM_DELIVERED]: websocketBodyTrItem;
  [WebsocketTopics.WF_CREATED]: websocketBodyWfCreated;
  [WebsocketTopics.CHECKLIST_CREATED]: websocketBodyChecklistCreated;
  [WebsocketTopics.CHECKLIST_OPERATION_STARTED]: websocketBodyChecklistOperationStartedEvent;
  [WebsocketTopics.BOM_CREATED]: websocketBodyBomCreated;
  [WebsocketTopics.BOM_UPDATED]: websocketBodyBomUpdated
  [WebsocketTopics.ASSEMBLY_STARTED]: websocketBodyAssemblyEvent;
  [WebsocketTopics.ASSEMBLY_PAUSED]: websocketBodyAssemblyEvent;
  [WebsocketTopics.ASSEMBLY_RESUMED]: websocketBodyAssemblyEvent;
  [WebsocketTopics.ASSEMBLY_FINISHED]: websocketBodyAssemblyEvent;
  [WebsocketTopics.ASSEMBLY_MATERIAL_UPDATED]: websocketBodyAssemblyEvent;
  [WebsocketTopics.ASSEMBLY_STATUS_UPDATED]: websocketBodyAssemblyEvent;
  [WebsocketTopics.CHECKLIST_OPERATION_RESULT_STARTED]: websocketBodyChecklistStartResultEvent;
  [WebsocketTopics.CHECKLIST_OPERATION_RESULT_UPDATED]: websocketBodyChecklistUpdateResultEvent;
  [WebsocketTopics.CHECKLIST_OPERATION_RESULT_REPORT_CREATED]: websocketBodyChecklistCreateReportEvent;
  [WebsocketTopics.CHECKLIST_OCCURRENCE_CREATED]: IChecklistOccurrenceResponse;
  [WebsocketTopics.CHECKLIST_OPERATION_RESULT_ESCALATED]: websocketBodyChecklistEscalationEvent;
  [WebsocketTopics.CHECKLIST_OPERATION_ENDED]: websocketBodyChecklistOperationEndedEvent;
  [WebsocketTopics.USER_NOTIFICATIONS]: PushPayload;
}
