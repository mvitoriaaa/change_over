import {ApiWf} from './Wf';

export interface ApiTrItem {
  id: number;
  trNumber: string;
  workOrder: WorkOrder;
  isWfGenerated: ApiWf;
  status: string;
  percentageSeparation: number;
  deliveryPercentage: number;
}

export interface WorkOrder {
  bom: any | null;
  feederList: any | null;
  finalPpid: string | null;
  finalizedAt: string | null;
  groups: string;
  id: number;
  initialPpid: string | null;
  openedAt: string;
  partNumber: string;
  priority: number;
  quantity: number;
  smtLine: string;
  userCreation: string;
  woNumber: string;
  woSapNumber: string;
  workOrderStatus: string;
}

