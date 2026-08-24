import {inject, Injectable} from '@angular/core';
import {HttpClient} from '@angular/common/http';
import {Observable} from 'rxjs';

export interface SupportTicketRequest {
  userName: string;
  category: string;
  description: string;
  attachment: File | null;
}

export interface SupportTicketResponse {
  id: string;
  ticketNumber: string;
  status: string;
  createdAt: string;
}

@Injectable({
  providedIn: 'root'
})
export class SupportService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = '';

  createTicket(ticket: SupportTicketRequest): Observable<SupportTicketResponse> {
    return this.http.post<SupportTicketResponse>(this.apiUrl, ticket);
  }

  getTickets(): Observable<SupportTicketResponse[]> {
    return this.http.get<SupportTicketResponse[]>(this.apiUrl);
  }

  getTicket(id: string): Observable<SupportTicketResponse> {
    return this.http.get<SupportTicketResponse>(`${this.apiUrl}/${id}`);
  }
}
