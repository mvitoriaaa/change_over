import {inject, Injectable} from '@angular/core';
import {HttpClient, HttpParams} from '@angular/common/http';
import {Observable} from 'rxjs';
import {environment} from '../../environments/environment';
import {IChecklistOccurrenceResponse} from '../models/checklist-execution';

export type ChecklistOccurrenceLiveGroupBy = 'POST' | 'DEPARTMENT';
export type ChecklistOccurrenceLiveSectionType = 'OPERATION' | 'POST' | 'DEPARTMENT';

export interface ChecklistOccurrenceLiveSummary {
  totalOccurrences: number;
  totalExecutionMinutes: number;
  pctItemsPending: number;
  pctItemsWithOccurrence: number;
}

export interface ChecklistOccurrenceLiveSection {
  sectionType: ChecklistOccurrenceLiveSectionType;
  sectionKey: string | null;
  checklistOperationId: number | null;
  woSapNumber: string | null;
  smtLine: string | null;
  partNumber: string | null;
  status: string | null;
  occurrences: IChecklistOccurrenceResponse[];
}

export interface ChecklistOccurrenceLiveFilterOptions {
  woSapNumbers: string[];
  smtLines: string[];
  partNumbers: string[];
}

export interface ChecklistOccurrenceLiveFilters {
  woSapNumbers?: string[];
  smtLines?: string[];
  partNumbers?: string[];
  technique?: boolean;
}

@Injectable({ providedIn: 'root' })
export class ChecklistOccurrenceLiveService {
  private readonly http = inject(HttpClient);
  private readonly base = `${environment.apiUrl}/checklist-occurrence/live`;

  getSummary(filters: ChecklistOccurrenceLiveFilters): Observable<ChecklistOccurrenceLiveSummary> {
    return this.http.get<ChecklistOccurrenceLiveSummary>(`${this.base}/summary`, { params: this.buildParams(filters) });
  }

  getSections(
    filters: ChecklistOccurrenceLiveFilters,
    groupBy: ChecklistOccurrenceLiveGroupBy = 'DEPARTMENT'
  ): Observable<ChecklistOccurrenceLiveSection[]> {
    const params = this.buildParams(filters).set('groupBy', groupBy);
    return this.http.get<ChecklistOccurrenceLiveSection[]>(`${this.base}/sections`, { params });
  }

  getFilterOptions(): Observable<ChecklistOccurrenceLiveFilterOptions> {
    return this.http.get<ChecklistOccurrenceLiveFilterOptions>(`${this.base}/filter-options`);
  }

  private buildParams(filters: ChecklistOccurrenceLiveFilters): HttpParams {
    let params = new HttpParams();
    filters.woSapNumbers?.forEach(v => (params = params.append('woSapNumbers', v)));
    filters.smtLines?.forEach(v => (params = params.append('smtLines', v)));
    filters.partNumbers?.forEach(v => (params = params.append('partNumbers', v)));
    if (filters.technique !== undefined) params = params.set('technique', filters.technique);
    return params;
  }
}
