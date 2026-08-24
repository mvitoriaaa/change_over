import {ApiWorkOrder} from './workOrder';

export type ChecklistExecutionStatus = 'INCOMING' | 'IN_PROGRESS' | 'FINISHED';
export type CheckListType = 'Single' | 'Double';
export type ChecklistStatus = 'APPROVED' | 'PENDING' | 'REJECTED';
export type ChecklistAction = "PLAY" | "RESPONSE" | "REPORT";

export interface IChecklistExecution {
  id: number;
  workOrder: ApiWorkOrder;
  checklist: IChecklist;
  startTime: string | null;
  endTime: string | null;
  status: ChecklistExecutionStatus;
  type: string | null;
  createdAt: string;
  results: IChecklistResult[];
  flowTitle: string | null;
  departmentSummary?: IDepartmentSummary[];
  autoScaleParticipants?: IAutoScaleParticipant[];
}

export interface IAutoScaleParticipant {
  registrationNumber: string | null;
  name: string | null;
  responsibility: string;
  delayMinutes: number | null;
  position: number | null;
}

export interface IDepartmentSummary {
  department: string;
  total: number;
  completed: number;
  pending: number;
  percentage: number;
}

export interface IChecklist {
  id: number;
  productName: string | null;
  partNumber: string;
  status: ChecklistStatus;
  enable: boolean;
  createdBy: string;
  uploadedAt: string;
  type: CheckListType;
  observation: string;
  itensChecklist: IChecklistItem[];
  totalTime: string;
  lineSmt: ILineSmt;
}

export interface IChecklistItem {
  id: number;
  post: IPost;
  department: IDepartment;
  description: string;
  activityTime: string;
  createdBy: string;
  result: IChecklistResult;
  position: number;
  requirements: IRequirement[];
}

export interface IRequirement {
  id: number;
  post: string;
  department: string;
  description: string;
  position: number;
  [key: string]: any;
}

export interface IPost {
  id: number;
  name: string;
  description: string;
}

export interface IDepartment {
  id: number;
  name: string;
  description: string;
}

export interface ILineSmt {
  name: string;
  description: string;
}

export interface IChecklistResult {
  id: number;
  startTime: string | null;
  endTime: string | null;
  value: string;
  checklistItem: IChecklistItem;
  resultReports: IChecklistResultReport[];
  operators: IChecklistResultOperator[];
  autoEscalation?: boolean;
  [key: string]: any;
}

export interface IChecklistItemResume {
  id: number;
}

export interface IChecklistResultReport {
  id: number;
  report: string;
  checklistOperationResult?: IChecklistResult;
  time: string | null;
  [key: string]: any;
}

export interface IChecklistResultOperator {
  id: number;
  action: ChecklistAction;
  time: string;
  value: string | null;
  operatorId: string;
  operatorName: string;
}

export interface IActionMetadata {
  operatorId: string;
  operatorName: string;
  operatorDepartmentIds: number[];
  value?: string;
}

export interface IOccurrenceItem {
  technique: boolean;
  problem: string;
  solution: string;
}

export interface IChecklistOccurrenceRequest {
  checklistOperationResultId: number;
  technique: boolean;
  occurrence: string;
  solution: string;
  feedback: boolean;
  iaSolution?: string;
}

export interface IChecklistOccurrenceResponse {
  id: number;
  checklistOperationResultId: number;
  externalId: number | null;
  technique: boolean;
  occurrence: string;
  solution: string;
  feedback: boolean;
  iaSolution: string | null;
  createdAt: string;
  updatedAt: string;
  createdBy: string;
  updatedBy: string;
  operatorName: string | null;
  checklistOperationId: number | null;
  checklistItemDescription: string | null;
  postName: string | null;
  departmentName: string | null;
  woSapNumber: string | null;
  smtLine: string | null;
  partNumber: string | null;
}

export interface IPageResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
}

export interface IStartChecklist extends IActionMetadata {
}

export interface IChecklistUpdateResult extends IActionMetadata {
  value: string;
}

export interface IChecklistCreateResultReport {
  report: string;
  operatorId: string;
}


export interface IDepartmentProgress {
  department: string;
  completed: number;
  total: number;
  percentage: number;
  departmentSummary?: IDepartmentSummary[];
}
