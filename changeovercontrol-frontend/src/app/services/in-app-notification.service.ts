import {inject, Injectable} from '@angular/core';
import {HttpClient, HttpParams} from '@angular/common/http';
import {Observable, Subject, tap} from 'rxjs';
import {environment} from '../../environments/environment';

export interface InAppNotification {
  recipientId: number;
  notificationId: number;
  contextType: string;
  contextId: number;
  subject: string;
  message: string;
  subjectEn: string;
  messageEn: string;
  readAt: string | null;
  createdAt: string;
}

export interface InAppNotificationPage {
  content: InAppNotification[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
}

@Injectable({providedIn: 'root'})
export class InAppNotificationApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/in-app-notifications`;
  private readonly notificationsChangedSubject = new Subject<void>();

  readonly notificationsChanged$ = this.notificationsChangedSubject.asObservable();

  getUnreadCount(): Observable<number> {
    return this.http.get<number>(`${this.baseUrl}/count`);
  }

  getRecentUnread(): Observable<InAppNotification[]> {
    return this.http.get<InAppNotification[]>(`${this.baseUrl}/recent-unread`);
  }

  getAll(page = 0, size = 20, status = 'ALL', startDate?: string, endDate?: string): Observable<InAppNotificationPage> {
    let params = new HttpParams()
      .set('page', String(page))
      .set('size', String(size))
      .set('status', status);
    if (startDate) params = params.set('startDate', startDate);
    if (endDate) params = params.set('endDate', endDate);
    return this.http.get<InAppNotificationPage>(this.baseUrl, {params});
  }

  markAsRead(recipientId: number): Observable<void> {
    return this.http.patch<void>(`${this.baseUrl}/${recipientId}/read`, {}).pipe(
      tap(() => this.notificationsChangedSubject.next()),
    );
  }

  markAsUnread(recipientId: number): Observable<void> {
    return this.http.patch<void>(`${this.baseUrl}/${recipientId}/unread`, {}).pipe(
      tap(() => this.notificationsChangedSubject.next()),
    );
  }

  markAllAsRead(): Observable<void> {
    return this.http.patch<void>(`${this.baseUrl}/read-all`, {}).pipe(
      tap(() => this.notificationsChangedSubject.next()),
    );
  }
}
