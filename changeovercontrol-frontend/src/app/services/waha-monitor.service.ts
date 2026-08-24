import {inject, Injectable} from '@angular/core';
import {HttpClient, HttpParams} from '@angular/common/http';
import {Observable} from 'rxjs';
import {environment} from '../../environments/environment';

export interface WahaMonitorStats {
  dailySentCount: number;
  dailySendLimit: number;
  pendingQueueCount: number;
  dailyLimitReached: boolean;
  circuitBreakerOpen: boolean;
  circuitBreakerOpenedAt: string | null;
  alertThreshold: number;
  suspensionThreshold: number;
  maxPerHour: number;
  hourlySentCount: number;
}

export interface WahaAlertLog {
  id: number;
  checklistOperationId: number;
  smtLineName: string;
  partNumber: string;
  whatsappGroupId: string;
  message: string;
  templateNumber: number;
  delayedItemNumbers: string;
  overallDelayMinutes: number | null;
  status: 'SENT' | 'FAILED' | 'SKIPPED';
  sentAt: string;
  errorMessage: string | null;
  flowId: number | null;
}

export interface WahaAlertQueue {
  id: number;
  checklistOperationId: number;
  scheduledSendAt: string;
  status: 'PENDING' | 'SENT' | 'SKIPPED';
  createdAt: string;
}

export interface WahaHourlyStat {
  hour: number;
  count: number;
}

export interface WahaHealthStatus {
  down: boolean;
  consecutiveFailures: number;
  failuresThreshold: number;
  downSince: string | null;
  healthCheckEnabled: boolean;
}

export interface Page<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
}

@Injectable({providedIn: 'root'})
export class WahaMonitorService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/waha-monitor`;
  private readonly healthUrl = `${environment.apiUrl}/waha-health`;

  getStats(): Observable<WahaMonitorStats> {
    return this.http.get<WahaMonitorStats>(`${this.baseUrl}/stats`);
  }

  getHealthStatus(): Observable<WahaHealthStatus> {
    return this.http.get<WahaHealthStatus>(`${this.healthUrl}/status`);
  }

  getLogs(page = 0, size = 20): Observable<Page<WahaAlertLog>> {
    const params = new HttpParams().set('page', page).set('size', size);
    return this.http.get<Page<WahaAlertLog>>(`${this.baseUrl}/logs`, {params});
  }

  getPendingQueue(): Observable<WahaAlertQueue[]> {
    return this.http.get<WahaAlertQueue[]>(`${this.baseUrl}/queue`);
  }

  getHourlyStats(): Observable<WahaHourlyStat[]> {
    return this.http.get<WahaHourlyStat[]>(`${this.baseUrl}/hourly-stats`);
  }

  connectSse(token: string): EventSource {
    return new EventSource(`${this.baseUrl}/events?token=${encodeURIComponent(token)}`);
  }
}
