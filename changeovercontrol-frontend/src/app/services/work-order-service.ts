import {inject, Injectable, signal} from '@angular/core';
import {HttpClient, HttpParams} from '@angular/common/http';
import {catchError, finalize, map, Observable, of} from 'rxjs';
import {TableData} from '../components/app-table/app-table.component';
import {ApiWorkOrder} from '../models/workOrder';
import {environment} from '../../environments/environment.development';
import {getStatusFromKey} from '../shared/enums/status';

export interface WorkOrderHistoryItem {
  id: number;
  revisionDate: string | null;
  revisionType: 'ADD' | 'MOD' | 'DEL';
  changedFields: { [key: string]: string };
  user?: string;
}

export interface PaginatedHistoryResponse {
  content: WorkOrderHistoryItem[];
  totalElements: number;
}

export interface SortCriteria {
  property: string;
  direction: string;
}

export interface PaginatedResponse {
  content: ApiWorkOrder[];
  totalElements: number;
}

export interface PaginatedWorkOrdersResponse {
  tableData: TableData[];
  totalItems: number;
}

export interface WorkOrderFilters {
  priorities?: number[];
  partNumbers?: string[];
  smtLines?: string[];
  statuses?: string[];
  startDate?: string;
  startTime?: string;
  endDate?: string;
}

export interface WorkOrderCreateRequest {
  externalId?: number;
  woNumber: string | null;
  woSapNumber: string;
  partNumber: string;
  partNumberDescription: string;
  smtLine: string;
  quantity?: number;
  group?: string;
  userCreation: number;
  openedAt: string;
}

@Injectable({
  providedIn: 'root'
})
export class WorkOrderService {
  private http = inject(HttpClient);
  private apiUrl = environment.apiUrl;

  public readonly loading = signal(false);
  public readonly error = signal<string | null>(null);

  getWorkOrders(
    page: number,
    size: number,
    filters: WorkOrderFilters,
    tab: 'atuais' | 'historico',
    sort: SortCriteria[],
    keyword?: string | null
  ): Observable<PaginatedWorkOrdersResponse> {
    this.loading.set(true);
    this.error.set(null);

    const endpoint = tab === 'atuais'
      ? '/work-orders/current-view-tab'
      : '/work-orders/history-view-tab';
    const url = `${this.apiUrl}${endpoint}`;

    let params = new HttpParams()
      .set('page', page.toString())
      .set('size', size.toString());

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
    if (sort?.length) {
      sort.forEach(criteria => {
        params = params.append('sort', `${criteria.property},${criteria.direction}`);
      });
    }

    return this.http.get<PaginatedResponse>(url, {params}).pipe(
      map(response => ({
        tableData: this.mapToTableData(response.content),
        totalItems: response.totalElements
      })),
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

  setWorkOrderPriority(
    id: number,
    priority: number,
    inCascade: boolean
  ): Observable<any> {
    const url = `${this.apiUrl}/work-orders/set-priority`;
    const body = {id, priority, inCascade};
    return this.http.post(url, body);
  }

  getPartNumbers(): Observable<string[]> {
    return this.http.get<string[]>(`${this.apiUrl}/work-orders/get-part-numbers`);
  }

  getSmtLines(): Observable<string[]> {
    return this.http.get<string[]>(`${this.apiUrl}/work-orders/get-smt-lines`);
  }

  createWorkOrder(request: WorkOrderCreateRequest): Observable<ApiWorkOrder> {
    return this.http.post<ApiWorkOrder>(`${this.apiUrl}/work-orders`, request);
  }

  getWorkOrderHistory(workOrderId: number): Observable<WorkOrderHistoryItem[]> {
    const url = `${this.apiUrl}/work-orders/work-order-history/${workOrderId}`;

    const params = new HttpParams()
      .set('sort', 'revisionDate,desc')
      .set('size', '3');

    return this.http.get<PaginatedHistoryResponse>(url, {params}).pipe(
      map(response => response.content)
    );
  }

  private mapToTableData(workOrders: ApiWorkOrder[]): TableData[] {
    if (!workOrders) {
      return [];
    }
    return workOrders.map(wo => ({
      id: wo.id,
      workOrder: wo.woNumber,
      woSap: (wo as any).woSapNumber,
      partNumber: wo.partNumber,
      partNumberDescription: wo.partNumberDescription,
      quantidade: wo.quantity ?? 0,
      linhaSmt: wo.smtLine,
      priority: wo.priority,
      dataAbertura: wo.openedAt,
      dataFinalizacao: (wo as any).finalizedAt || null,
      status: getStatusFromKey(wo.workOrderStatus)
    }));
  }
}
