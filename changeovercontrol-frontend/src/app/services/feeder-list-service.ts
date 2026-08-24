import {inject, Injectable, signal} from '@angular/core';
import {environment} from '../../environments/environment';
import {HttpClient, HttpParams} from '@angular/common/http';
import {TableData} from '../components/app-table/app-table.component';
import {catchError, finalize, map, Observable, of} from "rxjs";
import {ApiFeederList} from "../models/feederList";
import {Status} from '../shared/enums/status';

export interface PaginatedFeederListResponse {
  content: ApiFeederList[];
  totalElements: number;
}

export interface FeederListHistoryItem {
  id: number;
  revisionDate: string | null;
  revisionType: 'ADD' | 'MOD' | 'DEL';
  changedFields: { [key: string]: string };
  user?: string;
  register?: string;
  message?: string;
  version?: string;
}

export interface FeederFilters {
  keyword?: string,
  partNumbers?: string[];
  startDate?: string;
  endDate?: string;
}

export interface PaginatedHistoryResponse {
  content: FeederListHistoryItem[];
  totalElements: number;
}

@Injectable({
  providedIn: 'root'
})
export class FeederListService {
  private http = inject(HttpClient);
  private readonly API_URL = `${environment.apiUrl}/feeder-list`;

  public readonly loading = signal(false);
  public readonly error = signal<string | null>(null);

  getFeederLists(
    page: number,
    size: number,
    filters: FeederFilters,
  ) {
    this.loading.set(true);

    const url = `${this.API_URL}`;

    let params = new HttpParams()
      .set('page', page.toString())
      .set('size', size.toString());

    Object.entries(filters).forEach(([key, value]) => {
      if (value !== undefined && value !== null && value !== '') {
        if (Array.isArray(value) && value.length > 0) {
          params = params.set(key, value.join(','));
        } else if (!Array.isArray(value) && String(value).trim()) {
          params = params.set(key, String(value));
        }
      }
    });

    return this.http.get<PaginatedFeederListResponse>(url, {params})
      .pipe(
        map(response => (
          {
          tableData: this.mapToTableData(response.content),
          totalItems: response.totalElements,
        })),
        catchError(err => {
          console.error('Erro na requisição:', err);
          this.error.set('Não foi possível carregar as ordens de serviço.');
          return of({tableData: [], totalItems: 0});
        }),
        finalize(() => {
          this.loading.set(false);
        })
      );
  }

  getPartNumbers(): Observable<string[]> {
    let url = `${this.API_URL}/get-part-numbers`;
    return this.http.get<string[]>(url);
  }

  getFeederListHistory(partNumber: string): Observable<FeederListHistoryItem[]> {
    let url = `${this.API_URL}/history/${partNumber}`;

    const params = new HttpParams()
      .set('sort', 'revisionDate,desc')
      .set('size', '3');

    return this.http.get<PaginatedHistoryResponse>(url, {params})
      .pipe(
        map(response => response.content)
      );
  }

  informFeederList(partNumber: string, group: string): Observable<void> {
    const formData = new FormData();
    formData.append('partNumber', partNumber);
    formData.append('group', group);
    return this.http.post<any>(
      this.API_URL,
      formData
    );
  }

  getFeederListHistoryFull(
    partNumber: string,
    page: number,
    size: number,
    sort: string = 'revisionDate,desc',
    startDate?: string,
    endDate?: string
  ): Observable<PaginatedHistoryResponse> {
    let params = new HttpParams()
      .set('page', page)
      .set('size', size)
      .set('sort', sort);
    if (startDate) params = params.set('startDate', startDate);
    if (endDate) params = params.set('endDate', endDate);
    return this.http.get<PaginatedHistoryResponse>(`${this.API_URL}/history/${partNumber}`, {params});
  }

  private isFeederListGenerated(value: boolean | null): string {
    if (value == null) {
      return "-"
    } else if (value) {
      return "Sim"
    }
    return "Não";
  }

  private mapToTableData(feederList: ApiFeederList[]): TableData[] {
    if (!feederList) {
      return [];
    }
    return feederList.map(feeder => ({
      id: feeder.id,
      partNumber: feeder.partNumber,
      plateRevision: feeder.plateRevision,
      feederListRevision: feeder.feederListRevision,
      bomRevision: feeder.bomRevision,
      isCreatedByLastBom: feeder.isCreatedByLastBom,
      userCreation: feeder.userCreation,
      versionFile: feeder.versionFile,
      group: feeder.group,
      feederListImport: (feeder as any).feederListImport || null,
      creationDate: feeder.creationDate,
      bomUpdated: feeder.isCreatedByLastBom !== null ? "Sim" : "-",
      feederListGenerated: this.isFeederListGenerated(feeder.isCreatedByLastBom),
      status: feeder.isCreatedByLastBom ? Status.COMPLETED : Status.IN_PROGRESS
    }));
  }
}
