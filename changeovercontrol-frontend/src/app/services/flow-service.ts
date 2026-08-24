import {inject, Injectable} from '@angular/core';
import {HttpClient, HttpParams} from '@angular/common/http';
import {lastValueFrom, Observable} from 'rxjs';
import {environment} from '../../environments/environment';
import {Department} from './user-service';
import {AbsenceResponseWithRegistrations} from './absence-sign-service';

export interface FlowRegistrationRequest {
  position: number;
  responsibility: string;
  delayMinutes: number;
  registrationNumber: string;
}

export interface CurrentEmployee {
  currentEmployee: String;
}

export interface FlowCreateRequest {
  title: string;
  sequential: boolean;
  useTo: string;
  enabled: boolean;
  sendEmail?: boolean;
  sendWhatsapp?: boolean;
  whatsappGroupId?: string | null;
  registration?: FlowRegistrationRequest[] | null;
}

export interface FlowUpdateRegistrationRequest {
  id?: number;
  position: number;
  responsibility: string;
  delayMinutes: number;
  registrationNumber: string;
}

export interface FlowUpdateRequest {
  id?: number;
  title?: string;
  sequential?: boolean;
  useTo?: string;
  enabled?: boolean;
  sendEmail?: boolean;
  sendWhatsapp?: boolean;
  whatsappGroupId?: string | null;
  registration?: FlowUpdateRegistrationRequest[];
}

export interface FlowUserResume {
  fullName: string;
  registrationNumber: string;
  corporatePhoneNumber: string;
  corporateEmail: string;
  departments: { id: number; name: string; description: string }[];
}

export interface FlowRegistrationResponse {
  id: number;
  position: number;
  responsibility: string;
  delayMinutes: number;
  registrationNumber: string;
  user?: FlowUserResume;
  absenceSigns?: AbsenceResponseWithRegistrations[]
}

export interface FlowResponse {
  id: number;
  title: string;
  sequential: boolean;
  useTo: string;
  enabled: boolean;
  sendEmail?: boolean;
  sendWhatsapp?: boolean;
  whatsappGroupId?: string | null;
  createdAt: string;
  updatedAt: string;
  createdBy: string;
  updatedBy: string;
  registration?: FlowRegistrationResponse[];
  departments?: Department[];
}

export interface WahaGroup {
  id: string;
  name: string;
}

export interface FlowListResponse {
  content: FlowResponse[];
  totalElements: number;
  totalPages: number;
  size: number;
  number: number;
}

@Injectable({
  providedIn: 'root',
})
export class FlowService {
  private readonly http = inject(HttpClient);
  private readonly API_URL = `${environment.apiUrl}/flow`;

  createFlow(request: FlowCreateRequest): Observable<FlowResponse> {
    return this.http.post<FlowResponse>(this.API_URL, request);
  }

  updateFlow(id: number, request: FlowUpdateRequest): Observable<FlowResponse> {
    return this.http.put<FlowResponse>(`${this.API_URL}/${id}`, request);
  }

  getFlowById(id: number): Observable<FlowResponse> {
    return this.http.get<FlowResponse>(`${this.API_URL}/${id}`);
  }

  deleteFlow(id: number): Observable<void> {
    return this.http.delete<void>(`${this.API_URL}/${id}`);
  }

  getAllFlows(keyword?: string, page?: number, size?: number, useTo?: string, excludeUseTo?: string, enabled?: boolean): Observable<FlowListResponse> {
    let params = new HttpParams();
    if (keyword) params = params.set('keyword', keyword);
    if (page !== undefined) params = params.set('page', page.toString());
    if (size !== undefined) params = params.set('size', size.toString());
    if (useTo) params = params.set('useTo', useTo);
    if (excludeUseTo) params = params.set('excludeUseTo', excludeUseTo);
    if (enabled !== undefined) params = params.set('enabled', enabled.toString());
    return this.http.get<FlowListResponse>(this.API_URL, {params});
  }

  getUseToList(isChecklist: boolean): Observable<{ value: string, description: string }[]> {
    const params = new HttpParams().set('isChecklist', isChecklist.toString());
    return this.http.get<{ value: string, description: string }[]>(`${this.API_URL}/use-to-list`, {params});
  }

  getResponsibilityList(isChecklist: boolean): Observable<{ value: string, description: string }[]> {
    const params = new HttpParams().set('isChecklist', isChecklist.toString());
    return this.http.get<{ value: string, description: string }[]>(`${this.API_URL}/responsibility-list`, {params});
  }

  getFlowHistory(id: number, page: number = 0, size: number = 100): Observable<{ content: any[] }> {
    const params = new HttpParams()
      .set('page', page.toString())
      .set('size', size.toString());
    return this.http.get<{ content: any[] }>(`${this.API_URL}/${id}/history`, { params });
  }

  public getWahaGroups(): Promise<WahaGroup[]> {
    return lastValueFrom(this.http.get<WahaGroup[]>(`${this.API_URL}/waha-groups`));
  }

  buildToggleRequest(row: FlowResponse): FlowUpdateRequest {
    return {
      id: row.id,
      title: row.title,
      sequential: row.sequential,
      useTo: row.useTo,
      enabled: !row.enabled,
      sendWhatsapp: row.sendWhatsapp,
      sendEmail: row.sendEmail,
      whatsappGroupId: row.whatsappGroupId,
      registration: (row.registration ?? []).map((reg: FlowRegistrationResponse) => ({
        id: reg.id,
        registrationNumber: reg.user?.registrationNumber ?? '',
        position: reg.position,
        responsibility: reg.responsibility,
        delayMinutes: reg.delayMinutes,
      })),
    };
  }
}
