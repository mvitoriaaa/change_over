import {inject, Injectable, signal} from '@angular/core';
import {HttpClient, HttpParams} from '@angular/common/http';
import {TableData} from '../../components/app-table/app-table.component';
import {getStatusFromKey} from '../../shared/enums/status';
import {environment} from '../../../environments/environment';
import {catchError, finalize, map, Observable, of} from 'rxjs';
import {ApiNextOperatorChecklist} from '../../models/nextOperatorChecklist';
import {ApiWorkOrder} from '../../models/workOrder';
import {ChecklistItem} from './checklist-service';
import {SortCriteria} from '../work-order-service';

export interface NextOperatorChecklistFilters {
  priorities?: number[];
  partNumbers?: string[];
  smtLines?: string[];
  statuses?: string[];
  startDate?: string;
  endDate?: string;
}

export interface PaginatedNextOperatorChecklistResponse {
  content: ApiNextOperatorChecklist[];
  totalElements: number;
}

export interface StartChecklistOperationResponse {
  timestamp: string;
  status: number;
  message: string;
  checklistOperationId: number;
}

@Injectable({
  providedIn: 'root',
})
export class OperatorChecklistService {

  generateReport(id: number): Observable<Blob> {
    const url = `${this.API_URL}/${id}/report`;
    return this.http.get(url, {responseType: 'blob'});
  }

  private http = inject(HttpClient);
  private readonly API_URL = `${environment.apiUrl}/checklist-operation`;
  private readonly WORK_ORDER_API_URL = `${environment.apiUrl}/work-orders/current-view-tab`;

  public readonly loading = signal(false);
  public readonly error = signal<string | null>(null);

  getPartNumbers(): Observable<string[]> {
    return this.http.get<string[]>(`${environment.apiUrl}/work-orders/get-part-numbers`);
  }

  getSmtLines(): Observable<string[]> {
    return this.http.get<string[]>(`${environment.apiUrl}/work-orders/get-smt-lines`);
  }

  getNextOperatorChecklist(
    page: number,
    size: number,
    filters: NextOperatorChecklistFilters,
    sort: SortCriteria[],
    keyword?: string | null,
  ) {
    this.loading.set(true);

    const url = `${this.WORK_ORDER_API_URL}`;

    let params = new HttpParams()
      .set('page', page.toString())
      .set('size', size.toString())

    if (sort?.length) {
      sort.forEach(criteria => {
        params = params.append('sort', `${criteria.property},${criteria.direction}`);
      });
    }

    if (filters.statuses?.length) {
      params = params.set('statuses', filters.statuses.join(','));
    }
    if (filters.priorities?.length) {
      params = params.set('priorities', filters.priorities.join(','));
    }
    if (filters.partNumbers?.length) {
      params = params.set('partNumbers', filters.partNumbers.join(','));
    }
    if (filters.smtLines?.length) {
      params = params.set('smtLines', filters.smtLines.join(','));
    }
    if (filters.startDate) {
      params = params.set('startDate', filters.startDate);
    }
    if (filters.endDate) {
      params = params.set('endDate', filters.endDate);
    }

    if (keyword) {
      params = params.set('keyword', keyword);
    }

    return this.http.get<{ content: ApiWorkOrder[]; totalElements: number }>(url, {params})
      .pipe(
        map(response => {
          this.error.set(null);
          return {
            tableData: this.mapWorkOrdersToTableData(response.content),
            totalItems: response.totalElements,
          };
        }),
        catchError(err => {
          console.error('Erro na requisição:', err);
          this.error.set('Não foi possível carregar as ordens de serviço.');
          return of({tableData: [], totalItems: 0});
        }),
        finalize(() => {
          this.loading.set(false);
        })
      );
  }

  private mapToTableData(nextOperatorChecklists: ApiNextOperatorChecklist[]): TableData[] {
    if (!nextOperatorChecklists) {
      return [];
    }

    return nextOperatorChecklists.map(next => {
      const mappedWorkOrder = this.mapWorkToTableData(next.workOrder);
      const mappedChecklist = this.mapChecklistToTableData(next.checklist);

      return {
        id: next.id,
        startTime: next.startTime || '-',
        endTime: next.endTime || '-',
        createdAt: next.createdAt,
        delayTime: next.delayTime || '-',
        totalTime: next.totalTime || '-',
        checkListStatus: getStatusFromKey(next.status),
        ...mappedWorkOrder,
        ...mappedChecklist,
        currentLocation: next.currentLocation
      };
    });
  }

  private mapWorkOrdersToTableData(workOrders: ApiWorkOrder[]): TableData[] {
    if (!workOrders) {
      return [];
    }

    return workOrders.map(wo => ({
      id: wo.id,
      workOrderId: wo.id,
      workOrderNumber: wo.woNumber,
      workOderSapNumber: wo.woSapNumber,
      workOrderPartNumber: wo.partNumber,
      workOrderGroups: wo.groups || '-',
      workOrderQuantity: wo.quantity ?? 0,
      workOrderSmtLine: wo.smtLine,
      workOrderPriority: wo.priority,
      workOrderPpidInicial: wo.initialPpid || '-',
      workOrderPpidFinal: wo.finalPpid || '-',
      workOrderOpenedAt: wo.openedAt,
      workOrderStatus: getStatusFromKey(wo.workOrderStatus),
      currentLocation: getStatusFromKey(wo.workOrderStatus)
    }));
  }

  private mapWorkToTableData(wo: ApiWorkOrder): any {
    if (!wo) return {};

    return {
      workOrderId: wo.id,
      workOrderNumber: wo.woNumber,
      workOderSapNumber: wo.woSapNumber,
      workOrderPartNumber: wo.partNumber,
      workOrderGroups: wo.groups || '-',
      workOrderQuantity: wo.quantity ?? 0,
      workOrderSmtLine: wo.smtLine,
      workOrderPriority: wo.priority,
      workOrderPpidInicial: wo.initialPpid || '-',
      workOrderPpidFinal: wo.finalPpid || '-',
      workOrderOpenedAt: wo.openedAt,
      workOrderStatus: getStatusFromKey(wo.workOrderStatus)
    };
  }

  private mapChecklistToTableData(checklist: ChecklistItem): any {
    if (!checklist) return {};

    return {
      checklistId: checklist.id,
    };
  }

  getHistoryOperatorChecklist(
    page: number,
    size: number,
    filters: NextOperatorChecklistFilters,
    sort: SortCriteria[],
    keyword?: string | null,
  ) {
    this.loading.set(true);

    const url = `${this.API_URL}`;

    let params = new HttpParams()
      .set('page', page.toString())
      .set('size', size.toString())

    if (sort?.length) {
      sort.forEach(criteria => {
        params = params.append('sort', `${criteria.property},${criteria.direction}`);
      });
    }

    if (filters.statuses?.length) {
      params = params.set('statuses', filters.statuses.join(','));
    }
    if (filters.priorities?.length) {
      params = params.set('priorities', filters.priorities.join(','));
    }
    if (filters.partNumbers?.length) {
      params = params.set('partNumbers', filters.partNumbers.join(','));
    }
    if (filters.smtLines?.length) {
      params = params.set('smtLines', filters.smtLines.join(','));
    }
    if (filters.startDate) {
      params = params.set('startDate', filters.startDate);
    }
    if (filters.endDate) {
      params = params.set('endDate', filters.endDate);
    }
    if (keyword) {
      params = params.set('keyword', keyword);
    }

    return this.http.get<PaginatedNextOperatorChecklistResponse>(`${url}/history-tab`, {params})
      .pipe(
        map(response => {
          this.error.set(null);
          return {
            tableData: this.mapToTableData(response.content),
            totalItems: response.totalElements,
          };
        }),
        catchError(err => {
          console.error('Erro na requisição:', err);
          this.error.set('Não foi possível carregar as ordens de serviço.');
          return of({tableData: [], totalItems: 0});
        }),
        finalize(() => {
          this.loading.set(false);
        })
      );
  }

  startNextOperatorChecklist(workOrderId: number, checklistId: number, flowId: number | null, type: string) {
    const url = `${this.API_URL}/start/${workOrderId}`;
    return this.http.post<StartChecklistOperationResponse>(url, {
      checklistId,
      flowId,
      type
    });
  }

  generateOperatorChecklistReport(id: number): Observable<Blob> {
    const url = `${this.API_URL}/${id}/report/v2`;
    return this.http.get(url, {responseType: 'blob'});
  }
}
