import {Injectable, signal} from '@angular/core';
import {HttpClient, HttpParams} from '@angular/common/http';
import {finalize, Observable} from 'rxjs';
import {environment} from '../../environments/environment';
import {map} from 'rxjs/operators';
import {WorkOrder} from '../models/trItem';

export interface AssemblyViewResponseDTO {
  id: string;
  materialReceivedPercentage: string;
  assemblyStatus: 'NO_STARTED' | 'IN_PROGRESS' | 'COMPLETED';
  standardCycleTime: number;
  startTime: Date | string;
  endTime: Date | string;
  startedBy: string;
  finishedBy: string;
  justification: string;
  doubleCheckPercentage: number;
  uploadedAt: Date | string;
  separationCompleted: boolean;
  checklistStatus: string;
  workOrder: WorkOrder;
}

export interface PaginatedHistoryResponse {
  content: HistoryItem[];
  totalElements: number;
}


export interface AssemblyPartNumberDTO {
  partNumber: string;
}

export interface AssemblySmtLineDTO {
  smtLine: string;
}

export interface AssemblyStartRequestDTO {
  workOrderId: number;
  startedBy: string;
}

export interface AssemblyFinishRequestDTO {
  assemblyId: number;
  finishedBy: string;
  justification?: string | null;
  doubleCheckPercentage: number | null;
}

export interface HistoryDTO {
  sourceOfChange: string;
  id: number;
  revisionDate: string;
  revisionType: 'ADD' | 'MOD' | 'DEL';
  user: string;
  matrícula: string;
  changedFields: {
    before: any;
    now: any;
  };
  message: string;
}

export interface HistoryItem {
  revisionType: string;
  revisionDate: string;
  sourceOfChange: string;
  user: string;
  register?: string;
  changedFields?: Record<string, any>;
  message: string;
  displayMessage?: string;
}

export interface AssemblyPartNumberDTO {
  partNumber: string;
}

export interface AssemblySmtLineDTO {
  smtLine: string;
}
@Injectable({
  providedIn: 'root',
})
export class MontagemService {
  private readonly API_BASE_URL = `${environment.apiUrl}/assembly`;

  loading = signal(false);
  error = signal<string | null>(null);

  constructor(private http: HttpClient) {
  }

  getMontagemsAtivas(filters: Record<string, any>, page: number, size: number): Observable<any> {
    this.loading.set(true);
    const params = this.buildParams(filters, page, size);
    return this.http.get<any>(`${this.API_BASE_URL}/active`, { params }).pipe(
      finalize(() => this.loading.set(false))
    );
  }

  // MÉTODO PARA ABA HISTÓRICO
  getMontagemsHistorico(filters: Record<string, any>, startDate: string | null, endDate: string | null, page: number, size: number): Observable<any> {
    this.loading.set(true);
    let params = this.buildParams(filters, page, size);
    if (startDate) params = params.append('startDate', startDate);
    if (endDate) params = params.append('endDate', endDate);

    return this.http.get<any>(`${this.API_BASE_URL}/history-list`, { params }).pipe(
      finalize(() => this.loading.set(false))
    );
  }

  private buildParams(filters: Record<string, any>, page: number, size: number): HttpParams {
    let params = new HttpParams()
      .set('page', page.toString())
      .set('size', size.toString());

    Object.keys(filters).forEach(key => {
      const value = filters[key];
      if (value === null || value === undefined || value === '') return;

      let backendKey = key;
      if (key === 'search') backendKey = 'keyword';
      if (key === 'statuses' || key === 'status') backendKey = 'assemblyStatuses';

      if (Array.isArray(value)) {
        value.forEach(item => {
          let finalValue = item;
          if (backendKey === 'assemblyStatuses') {
            finalValue = this.mapFriendlyStatusToEnum(item);
          }
          params = params.append(backendKey, finalValue);
        });
      } else {
        params = params.append(backendKey, value);
      }
    });
    return params;
  }

  private mapFriendlyStatusToEnum(status: string): string {
    if (!status) return status;
    const normalizedStatus = status.trim();
    const map: Record<string, string> = {
      'Não Iniciado': 'NO_STARTED',
      'Em Andamento': 'IN_PROGRESS',
      'Concluído': 'COMPLETED'
    };

    return map[normalizedStatus] || normalizedStatus;
  }



  startAssembly(requestDTO: AssemblyStartRequestDTO): Observable<AssemblyViewResponseDTO> {
    return this.http.post<AssemblyViewResponseDTO>(`${this.API_BASE_URL}/start`, requestDTO);
  }

  finishAssembly(requestDTO: AssemblyFinishRequestDTO): Observable<AssemblyViewResponseDTO> {
    return this.http.post<AssemblyViewResponseDTO>(`${this.API_BASE_URL}/finish`, requestDTO);
  }

  getPartNumbers(): Observable<AssemblyPartNumberDTO[]> {
    return this.http.get<AssemblyPartNumberDTO[]>(`${this.API_BASE_URL}/part-numbers`);
  }

  getSmtLines(): Observable<AssemblySmtLineDTO[]> {
    return this.http.get<AssemblySmtLineDTO[]>(`${this.API_BASE_URL}/smt-lines`);
  }

  getAssemblyHistory(workOrderId: number): Observable<HistoryItem[]> {
    const url = `${this.API_BASE_URL}/assembly-history/${workOrderId}`;

    const params = new HttpParams()
      .set('sort', 'revisionDate,desc')
      .set('size', '3');

    return this.http.get<PaginatedHistoryResponse>(url, {params}).pipe(
      map(response => response.content)
    );
  }

}
