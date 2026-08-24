import {inject, Injectable, signal} from '@angular/core';
import {PaginatedHistoryResponse, SortCriteria, WorkOrderFilters, WorkOrderHistoryItem} from './work-order-service';
import {catchError, finalize, map, Observable, of} from 'rxjs';
import {TableData} from '../components/app-table/app-table.component';
import {HttpClient, HttpParams} from '@angular/common/http';
import {environment} from '../../environments/environment.development';
import {getStatusFromKey} from '../shared/enums/status';
import {ApiWf} from '../models/Wf';

export interface TableDataResponse {
  tableData: TableData[];
  totalItems: number;
}
export interface WfGenerateRequest {
  woSap: string;
  smtLine: string;
  partNumber: string;
}

export interface PaginatedResponseWf {
  content: ApiWf[];
  totalElements: number;
}

@Injectable({
  providedIn: 'root'
})

export class WfService {
  private http = inject(HttpClient);
  private apiUrl = environment.apiUrl;
  public readonly loading = signal(false);

  getWf(
    page: number,
    size: number,
    filters: WorkOrderFilters,
    sort: SortCriteria[],
    keyword: string | null
  ): Observable<TableDataResponse> {
    this.loading.set(true);
    const endpoint = '/wf';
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
    if (keyword && keyword.trim()) {
      params = params.set('keyword', keyword.trim());
    }

    return this.http.get<PaginatedResponseWf>(url, {params}).pipe(
      map(response => ({
        tableData: this.mapToTableData(response.content),
        totalItems: response.totalElements
      }
      )),
      catchError(err => {
        console.error('Erro na requisição:', err);
        return of({tableData: [], totalItems: 0});
      }),
      finalize(() => {
        this.loading.set(false);

      })
    );
  }

  getPartNumbers(): Observable<string[]> {
    return this.http.get<string[]>(`${this.apiUrl}/wf/get-part-numbers`);
  }

  getWfHistory(partNumber: string, woSapNumber: string): Observable<WorkOrderHistoryItem[]> {
    const url = `${this.apiUrl}/wf/history/${partNumber}`;

    const params = new HttpParams()
      .set('woSapNumber', woSapNumber)
      .set('sort', 'revisionDate,desc')
      .set('size', '3');

    return this.http.get<PaginatedHistoryResponse>(url, {params}).pipe(
      map(response => response.content)
    );
  }

  generateWf(request: WfGenerateRequest): Observable<void> {
    const url = `${this.apiUrl}/wf`;
    return this.http.post<void>(url, request);
  }

  private mapToTableData(wfs: ApiWf[]): TableData[] {
    if (!wfs) {
      return [];
    }
    return wfs.map(wf => ({
      id: wf.id,
      priority: wf.priority || '-',
      woSapNumber: wf.woSapNumber || '-',
      partNumber: wf.partNumber || '-',
      group: wf.group || '-',
      smtLine: wf.smtLine || '-',
      feederList: wf.feederList,
      wf: wf.wf,
      wfVersion: wf.wfVersion || '-',
      openedAt: wf.openedAt || '-',
      wfExport: wf.wf_export || '-',
      bomImport: wf.bomImport || '-',
      feederImport: wf.feederImport || '-',
      wfStatus: getStatusFromKey(wf.wfStatus) || '-'
    }));
  }
}
