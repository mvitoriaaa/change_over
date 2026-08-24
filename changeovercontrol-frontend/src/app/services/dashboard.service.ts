import {inject, Injectable} from '@angular/core';
import {HttpClient, HttpParams} from '@angular/common/http';
import {Observable} from 'rxjs';
import {environment} from '../../environments/environment';

export interface DashboardSummary {
  incomingCount: number;
  inProgressCount: number;
  completedCount: number;
  avgCompletionMinutes: number;
}

export interface DashboardAvgBySmtLine {
  smtLine: string;
  avgMinutes: number;
  count: number;
}

export interface DashboardBottleneck {
  itemDescription: string;
  avgExecutionMinutes: number;
}

export interface DashboardCompliance {
  onTimeCount: number;
  lateCount: number;
  avgDeviationMinutes: number;
}

export interface DashboardMonthlyTrend {
  year: number;
  month: number;
  count: number;
  isCurrentMonth: boolean;
}

export interface DashboardAvgByPartNumber {
  partNumber: string;
  avgMinutes: number;
  count: number;
}

export interface DashboardHistoryEntry {
  operationId: number;
  woNumber: string | null;
  woSapNumber: string | null;
  partNumber: string | null;
  smtLine: string | null;
  checklistName: string | null;
  checklistVersion: number | null;
  plannedMinutes: number | null;
  actualMinutes: number | null;
  delayMinutes: number | null;
  statusLabel: 'ON_TIME' | 'LATE';
  startTime: string | null;
  endTime: string | null;
  checklistStatus: string;
}

export interface ChangeoverData {
  summary: DashboardSummary;
  avgBySmtLine: DashboardAvgBySmtLine[];
  bottlenecks: DashboardBottleneck[];
  compliance: DashboardCompliance;
  monthlyTrend: DashboardMonthlyTrend[];
  avgByPartNumber: DashboardAvgByPartNumber[];
  recentHistory: DashboardHistoryEntry[];
}

export interface DashboardFilterOptions {
  smtLines: string[];
  partNumbers: string[];
}

export type DashboardPeriod = '7d' | '30d' | '6m' | '1y';

@Injectable({providedIn: 'root'})
export class DashboardService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/dashboard/changeover`;

  getChangeoverData(period: DashboardPeriod, smtLines: string[], partNumbers: string[]): Observable<ChangeoverData> {
    let params = new HttpParams().set('period', period);
    smtLines.forEach(l => { params = params.append('smtLine', l); });
    partNumbers.forEach(p => { params = params.append('partNumber', p); });
    return this.http.get<ChangeoverData>(this.baseUrl, {params});
  }

  getFilterOptions(): Observable<DashboardFilterOptions> {
    return this.http.get<DashboardFilterOptions>(`${this.baseUrl}/filter-options`);
  }
}
