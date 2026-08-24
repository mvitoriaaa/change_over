export interface ApiWorkOrder {
  id: number;
  woNumber: string;
  woSapNumber: string;
  partNumber: string;
  partNumberDescription: string;
  smtLine: string;
  groups: string;
  priority: number;
  quantity: number;
  userCreation: string;
  openedAt: string;
  initialPpid: string | null;
  finalPpid: string | null;
  workOrderStatus: string;
  checklistOperationStatus: string | null;
}
