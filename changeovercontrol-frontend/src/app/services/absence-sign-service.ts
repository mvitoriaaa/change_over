import {inject, Injectable, signal} from '@angular/core';
import {HttpClient} from '@angular/common/http';
import {Observable} from 'rxjs';
import {environment} from '../../environments/environment';

export interface AbsenceRequestWithRegistrations {
  startDate: string;
  endDate: string;
  registrationId: number;
  temporaryRegistrationsNumbers: string[];
}

export interface AbsenceResponseUpdate {
  id: number;
  startDate: string;
  endDate: string;
  temporaryRegistrationsNumbers: string[];
}

export interface AbsenceResponseWithRegistrations {
  id: number;
  startDate: string;
  endDate: string;
  createdAt: string;
  createdBy: string;
  updatedAt: string;
  updatedBy: string;
  temporaryRegistrations: any[]
}


@Injectable({
  providedIn: 'root',
})
export class AbsenceSignService {
  private readonly http = inject(HttpClient);
  private readonly API_URL = `${environment.apiUrl}/absence`;

  public readonly loading = signal(false);
  public readonly error = signal<string | null>(null);

  createAbsenceSign(request: AbsenceRequestWithRegistrations): Observable<AbsenceResponseWithRegistrations> {
    return this.http.post<AbsenceResponseWithRegistrations>(this.API_URL, request);
  }

  updateAbsenceSign(id: number, request: AbsenceResponseUpdate): Observable<AbsenceResponseWithRegistrations> {
    return this.http.put<AbsenceResponseWithRegistrations>(`${this.API_URL}/${id}`, request);
  }
}
