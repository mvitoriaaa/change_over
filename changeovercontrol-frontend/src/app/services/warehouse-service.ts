import {inject, Injectable, signal} from '@angular/core';
import {catchError, map, Observable, of} from 'rxjs';
import {environment} from '../../environments/environment';
import {HttpClient, HttpParams} from '@angular/common/http';
import {PaginatedHistoryResponse} from './feeder-list-service';
import {TableData} from '../components/app-table/app-table.component';
import {ApiTrItem} from '../models/trItem';
import {getStatusFromKey} from '../shared/enums/status';
import {SortCriteria} from './work-order-service';

export interface TrItemHistoryItem {
  id: number;
  revisionDate: string | null;
  revisionType: 'ADD' | 'MOD' | 'DEL';
  changedFields: { [key: string]: string };
  user?: string;
}

export interface PaginatedTrItemResponse {
  content: ApiTrItem[];
  totalElements: number;
}

export interface TrItemsFilters {
  priorities?: number[];
  partNumbers?: string[];
  smtLines?: string[];
  statuses?: string[];
  startDate?: string;
  endDate?: string;
}

@Injectable({
  providedIn: 'root'
})
export class WarehouseService {
  private http = inject(HttpClient);
  private readonly API_URL = `${environment.apiUrl}/tr-item`;
  public readonly error = signal<string | null>(null);

  private mapToTableData(trItems: ApiTrItem[]): TableData[] {
    if (!trItems) {
      return [];
    }

    return trItems.map(trItem => ({
      id: trItem.id,
      trNumber: trItem.trNumber,
      workOrderNumber: trItem.workOrder.woNumber,
      workOrderSAP: trItem.workOrder.woSapNumber,
      partNumber: trItem.workOrder.partNumber,
      smtLine: trItem.workOrder.smtLine,
      priority: trItem.workOrder.priority,
      status: getStatusFromKey(trItem.status),
      percentageSeparation: trItem.percentageSeparation,
      deliveryPercentage: trItem.deliveryPercentage,
      wfGenerated: trItem.isWfGenerated
    }));
  }

  getTrs(
    page: number,
    size: number,
    filters: TrItemsFilters,
    tab: 'atual' | 'historico',
    sort: SortCriteria[],
    keyword?: string | null
  ) {

    let url = tab == 'atual' ? `${this.API_URL}/current-view-tab` : `${this.API_URL}/history-view-tab`;

    let params = new HttpParams()
      .set('page', page.toString())
      .set('size', size.toString());


    Object.entries(filters)
      .forEach(([key, value]) => {
        if (value !== undefined && value !== null && value !== '') {
          if (Array.isArray(value) && value.length > 0) {
            params = params.set(key, value.join(','));
          } else if (!Array.isArray(value) && String(value).trim()) {
            params = params.set(key, String(value));
          }
        }
      });

    if (sort?.length) {
      sort.forEach(criteria => {
        params = params.append('sort', `${criteria.property},${criteria.direction}`);
      });
    }

    if (keyword?.length) {
      params = params.set('keyword', keyword)
    }

    return this.http.get<PaginatedTrItemResponse>(url, {params})
      .pipe(
        map(response => ({
          tableData: this.mapToTableData(response.content),
          totalItems: response.totalElements,
        })),
        catchError(err => {
          console.error('Erro na requisição:', err);
          this.error.set('Não foi possível carregar os TRs.');
          return of({tableData: [], totalItems: 0});
        }),
      );
  }

  getTrtHistory(workOrderSAP: string): Observable<TrItemHistoryItem[]> {
    let url = `${this.API_URL}/history/${workOrderSAP}`;

    const params = new HttpParams()
      .set('sort', 'revisionDate,desc')
      .set('size', '3');

    return this.http.get<PaginatedHistoryResponse>(url, {params})
      .pipe(
        map(response => response.content)
      );
  }

  getPartNumbers(): Observable<string[]> {
    let url = `${this.API_URL}/get-part-numbers`;
    return this.http.get<string[]>(url);
  }

  getSmtLines(): Observable<string[]> {
    let url = `${this.API_URL}/get-smt-lines`;
    return this.http.get<string[]>(url);
  }

  delivery(data: any): Observable<any> {
    let url = `${this.API_URL}/delivery`;
    return this.http.put(url, data);
  }
}
