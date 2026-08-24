import {Status} from '../shared/enums/status';
import {ChecklistItem} from '../services/checklist/checklist-service';
import {ApiWorkOrder} from './workOrder';

export interface ApiNextOperatorChecklist {
  id: number;
  checklist: ChecklistItem;
  workOrder: ApiWorkOrder;
  startTime: string;
  endTime: string;
  status: Status;
  totalTime: number;
  delayTime: number;
  createdAt: string;
  currentLocation: string;
}
