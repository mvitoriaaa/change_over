import {inject, Injectable} from '@angular/core';
import {HttpClient, HttpParams} from '@angular/common/http';
import {Observable} from 'rxjs';
import {environment} from '../../environments/environment';

export interface ChecklistDashboardSummary {
  totalOperations: number;
  avgExecutionMinutes: number;
  onTimeCount: number;
  lateCount: number;
  onTimePct: number;
  latePct: number;
}

export interface ChecklistDashboardTimeSeries {
  periodLabel: string;
  operationCount: number;
  avgMinutes: number;
  lateCount: number;
}

export interface ChecklistDashboardRankingEntry {
  groupKey: string;
  groupType: string;
  operationCount: number;
  avgExecutionMinutes: number;
  avgDelayMinutes: number;
  complianceRate: number;
}

export interface ChecklistDashboardRankingSection {
  title: string;
  groupType: string;
  entries: ChecklistDashboardRankingEntry[] | null;
  maxRankingDelay: number;
}

export interface ChecklistDashboardOperationRow {
  operationId: number;
  partNumber: string;
  smtLine: string;
  department: string;
  operatorRegistration: string;
  operatorName: string;
  startTime: string;
  endTime: string;
  totalMinutes: number;
  delayMinutes: number;
  status: string;
}

export interface ChecklistDashboardFilterOptions {
  departments: { id: number; name: string }[];
  smtLines: string[];
  partNumbers: string[];
}

export interface ChecklistDashboardFilters {
  startDate?: string;
  endDate?: string;
  departmentIds?: number[];
  smtLines?: string[];
  partNumbers?: string[];
}

export interface PageResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
}

@Injectable({ providedIn: 'root' })
export class ChecklistDashboardService {
  private readonly http = inject(HttpClient);
  private readonly base = `${environment.apiUrl}/checklist-operation/dashboard`;

  getSummary(filters: ChecklistDashboardFilters, standardDurationHours: number = 4): Observable<ChecklistDashboardSummary> {
    const params = this.buildParams(filters).set('standardDurationHours', standardDurationHours);
    return this.http.get<ChecklistDashboardSummary>(`${this.base}/summary`, { params });
  }

  getTimeSeries(
    filters: ChecklistDashboardFilters,
    groupBy: 'DAY' | 'WEEK' | 'MONTH' | 'NONE' = 'DAY',
    standardDurationHours: number = 4
  ): Observable<ChecklistDashboardTimeSeries[]> {
    const params = this.buildParams(filters)
      .set('groupBy', groupBy)
      .set('standardDurationHours', standardDurationHours);
    return this.http.get<ChecklistDashboardTimeSeries[]>(`${this.base}/time-series`, { params });
  }

  getRanking(
    filters: ChecklistDashboardFilters,
    sortBy: string = 'MOST_DELAYED',
    rankBy: string[] = ['SMT_LINE'],
    standardDurationHours: number = 4
  ): Observable<ChecklistDashboardRankingSection[]> {
    let params = this.buildParams(filters)
      .set('sortBy', sortBy)
      .set('standardDurationHours', standardDurationHours);
    rankBy.forEach(rb => (params = params.append('rankBy', rb)));
    return this.http.get<ChecklistDashboardRankingSection[]>(`${this.base}/ranking`, { params });
  }

  getOperations(
    filters: ChecklistDashboardFilters,
    sortBy: string = 'MOST_RECENT',
    page: number = 0,
    size: number = 20,
    standardDurationHours: number = 4
  ): Observable<PageResponse<ChecklistDashboardOperationRow>> {
    const params = this.buildParams(filters)
      .set('sortBy', sortBy)
      .set('page', page)
      .set('size', size)
      .set('standardDurationHours', standardDurationHours);
    return this.http.get<PageResponse<ChecklistDashboardOperationRow>>(`${this.base}/operations`, { params });
  }

  getFilterOptions(): Observable<ChecklistDashboardFilterOptions> {
    return this.http.get<ChecklistDashboardFilterOptions>(`${this.base}/filter-options`);
  }

  downloadPdf(
    filters: ChecklistDashboardFilters,
    sortBy: string = 'MOST_DELAYED',
    rankBy: string[] = ['SMT_LINE'],
    standardDurationHours: number = 4,
    chartMode: 'time' | 'count' = 'time'
  ): Observable<Blob> {
    const body = {
      startDate: filters.startDate ?? null,
      endDate: filters.endDate ?? null,
      departmentIds: filters.departmentIds ?? null,
      smtLines: filters.smtLines ?? null,
      partNumbers: filters.partNumbers ?? null,
      sortBy,
      rankBy,
      standardDurationHours,
      chartMode,
    };
    return this.http.post(`${this.base}/report/pdf`, body, { responseType: 'blob' });
  }

  private buildParams(filters: ChecklistDashboardFilters): HttpParams {
    let params = new HttpParams();
    if (filters.startDate) params = params.set('startDate', filters.startDate);
    if (filters.endDate) params = params.set('endDate', filters.endDate);
    filters.departmentIds?.forEach(id => (params = params.append('departmentIds', id)));
    filters.smtLines?.forEach(l => (params = params.append('smtLines', l)));
    filters.partNumbers?.forEach(p => (params = params.append('partNumbers', p)));
    return params;
  }
}
